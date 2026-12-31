// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.compat.dh;

import com.seibel.distanthorizons.api.enums.rendering.EDhApiTerrainRenderPass;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.objects.IDhApiTerrainBufferContainer;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.objects.IDhApiVertexBufferWrapper;
import com.seibel.distanthorizons.api.objects.util.IDhApiReadOnlyList;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeBufferRenderEvent;
import com.seibel.distanthorizons.api.objects.math.DhApiVec3f;
import com.seibel.distanthorizons.core.render.RenderParam;
import com.seibel.distanthorizons.coreapi.DependencyInjection.ApiEventInjector;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import mcopt.metal.bindings.MetalCalls;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Geometry owned by one DH render definition on one Metal device. Draw into an already configured terrain pass. */
public final class DhGeometry implements AutoCloseable {
	private static final int VERTEX_SLOT = 27; // mcmetal's vertex-buffer base
	public static final int STRIDE = 16; // POS_META_COLOR_MATERIAL_NORMAL_TEXTURE
	private final long context;
	private long sharedIndices;
	private int sharedQuads;
	private final boolean[] logged = new boolean[EDhApiTerrainRenderPass.values().length];
	// Render-thread state. Only change PSO at a boundary, never reorder DH's draws.
	private long normalPipeline, farPipeline, activePipeline, depth;
	private float fadeEnd, offsetX, offsetY, offsetZ;
	private boolean rejectBackFaces;
	private final DhApiVec3f modelOffset = new DhApiVec3f();
	private final DhApiBeforeBufferRenderEvent.EventParam beforeBuffer = new DhApiBeforeBufferRenderEvent.EventParam();
	private boolean closed;

	public DhGeometry(long context) {
		if (context == 0) throw new IllegalArgumentException("Missing Metal device");
		this.context = context;
	}

	/** mc_pipeline_new vertex layout prefix for the unchanged dh_terrain.vs.metal. */
	public static void writeLayout(IntBuffer descriptor) {
		descriptor.put(1).put(VERTEX_SLOT).put(STRIDE).put(0);
		descriptor.put(5);
		attribute(descriptor, 0, 0, 14);  // UShort3: xyz
		attribute(descriptor, 1, 6, 49);  // UShort: light and micro-offset
		attribute(descriptor, 2, 8, 9);   // UChar4Normalized: RGBA
		attribute(descriptor, 4, 13, 45); // UChar: face, byte 12 holds the material
		attribute(descriptor, 5, 14, 49); // UShort: texture tile
	}

	private static void attribute(IntBuffer desc, int location, int offset, int format) {
		desc.put(location).put(VERTEX_SLOT).put(offset).put(format);
	}

	/** Metal uses inline bytes for each model offset. Retain the integer origin until the camera is known. */
	public static final class Origin implements com.seibel.distanthorizons.api.interfaces.render.renderDef.objects.IDhApiTerrainContainerUniformBufferWrapper {
		private int x, y, z;
		private boolean valid;
		public void tryUpload(IDhApiTerrainBufferContainer container) {
			var corner = container.getMinCornerBlockPos();
			x = corner.x; y = corner.y; z = corner.z;
			valid = true;
		}
		public void close() { valid = false; }
	}

	public Buffer createBuffer() {
		if (closed) throw new IllegalStateException("DH geometry owner is closed");
		return new Buffer();
	}

	private long allocate(int bytes) {
		long buffer = MetalCalls.mcl_shared_tracked_buffer(context, bytes);
		if (buffer == 0) throw new OutOfMemoryError("Metal could not allocate " + bytes + " bytes of DH geometry");
		return buffer;
	}

	private long upload(ByteBuffer source) {
		int bytes = source.remaining();
		if (bytes == 0) return 0;
		long buffer = allocate(bytes);
		try {
			long address = MetalCalls.mc_buffer_contents(buffer);
			if (source.isDirect()) {
				MemoryUtil.memCopy(MemoryUtil.memAddress(source), address, bytes);
			} else {
				MemoryUtil.memByteBuffer(address, bytes).put(source.duplicate());
			}
			return buffer;
		} catch (RuntimeException | Error failure) {
			MetalCalls.mcl_release(buffer);
			throw failure;
		}
	}

	// DH 3.4 also uploads the same topology in per-mesh mode. Compare the
	// actual native bytes, including the last quad, before sharing. A custom
	// winding or sorted layout still gets its own immutable Metal buffer.
	private static boolean standardQuads(ByteBuffer source) {
		var data = source.duplicate().order(ByteOrder.nativeOrder());
		for (int v = 0; data.hasRemaining(); v += 4) {
			if (data.getInt() != v || data.getInt() != v + 1 || data.getInt() != v + 2
				|| data.getInt() != v + 2 || data.getInt() != v + 3 || data.getInt() != v) return false;
		}
		return true;
	}

	// Render thread only. Used for both omitted and byte-identical quad indices.
	private long sharedIndexBuffer(int quads) {
		if (quads <= sharedQuads) return sharedIndices;
		int capacity = Math.max(quads, Math.min(Integer.MAX_VALUE / 24, sharedQuads + sharedQuads / 2));
		int bytes = Math.multiplyExact(capacity, 6 * Integer.BYTES);
		long buffer = allocate(bytes);
		try {
			var indices = MemoryUtil.memByteBuffer(MetalCalls.mc_buffer_contents(buffer), bytes).order(ByteOrder.nativeOrder()).asIntBuffer();
			for (int q = 0; q < capacity; q++) {
				int v = q * 4;
				indices.put(v).put(v + 1).put(v + 2).put(v + 2).put(v + 3).put(v);
			}
		} catch (RuntimeException | Error failure) {
			MetalCalls.mcl_release(buffer);
			throw failure;
		}
		MetalCalls.mcl_release(sharedIndices);
		sharedIndices = buffer;
		sharedQuads = capacity;
		return buffer;
	}

	public final class Buffer implements IDhApiVertexBufferWrapper {
		private long vertices, indices;
		private int vertexCount, indexedVertices, maxX, maxZ;
		private DhFaceRanges ranges;
		private boolean released;

		private Buffer() {}

		private void checkOpen() {
			if (released) throw new IllegalStateException("DH buffer has been released");
		}

		@Override
		public synchronized void uploadVertexBuffer(ByteBuffer source, int count) {
			checkOpen();
			if (count < 0 || count % 4 != 0 || source.remaining() != Math.multiplyExact(count, STRIDE))
				throw new IllegalArgumentException("Invalid DH terrain vertex data");
			// UShort3 coordinates are nonnegative. Use the actual uploaded range, including
			// custom meshes. Publish bounds and storage under the same lock.
			var data = source.duplicate().order(ByteOrder.nativeOrder());
			int x = 0, z = 0;
			for (int i = data.position(); i < data.limit(); i += STRIDE) {
				x = Math.max(x, data.getChar(i));
				z = Math.max(z, data.getChar(i + 4));
			}
			var faces = DhFaceRanges.scan(data);
			long next = upload(source);
			ranges = faces;
			maxX = x;
			maxZ = z;
			MetalCalls.mcl_release(vertices);
			vertices = next;
			vertexCount = count;
		}

		@Override
		public synchronized void uploadIndexBuffer(ByteBuffer source, int count) {
			checkOpen();
			if (count < 0 || count % 4 != 0 || source.remaining() != Math.multiplyExact(count / 4, 6 * Integer.BYTES))
				throw new IllegalArgumentException("Invalid DH quad index data");
			long next = standardQuads(source) ? 0 : upload(source);
			MetalCalls.mcl_release(indices);
			indices = next;
			indexedVertices = next == 0 ? 0 : count;
		}

		@Override
		public synchronized int getVertexCount() { return vertexCount; }

		// The entire mesh must lie beyond one side of the square enclosing the
		// fade. This also bounds points inside triangles crossing the view frustum.
		private boolean beyondFade(float x, float z, float end) {
			return x > end || z > end || x + maxX < -end || z + maxZ < -end;
		}

		private synchronized void draw(long encoder) {
			if (vertexCount == 0) return;
			if (farPipeline != 0) {
				long next = beyondFade(offsetX, offsetZ, fadeEnd) ? farPipeline : normalPipeline;
				if (next != activePipeline) {
					MetalCalls.mc_r_pipeline(encoder, next, depth, 1, 0, 0, 0, 3);
					activePipeline = next;
				}
			}
			int quads = vertexCount / 4;
			int hidden = rejectBackFaces && ranges != null && indices == 0
				? ranges.hidden(offsetX, offsetY, offsetZ) : 0;
			long ibo = indices != 0 && indexedVertices >= vertexCount ? indices : sharedIndexBuffer(quads);
			MetalCalls.mc_r_vertex_buffer(encoder, VERTEX_SLOT, vertices, 0);
			MetalCalls.mc_r_index(encoder, ibo, 1);
			// Merge adjoining visible runs. Offsets are in indices, not bytes.
			int first = 0;
			while (hidden != 0) {
				int skip = Integer.numberOfTrailingZeros(hidden);
				int end = skip == 0 ? 0 : ranges.end(skip - 1);
				if (end > first) MetalCalls.mc_r_draw_indexed(encoder, end - first, 1, first, 0, 0);
				first = ranges.end(skip);
				hidden &= hidden - 1;
			}
			if (first < quads * 6) MetalCalls.mc_r_draw_indexed(encoder, quads * 6 - first, 1, first, 0, 0);
		}

		@Override
		public synchronized void close() {
			if (released) return;
			released = true;
			// The command buffers created by mcmetal retain encoded resources. Never rewrite uploaded storage in place.
			MetalCalls.mcl_release(vertices);
			MetalCalls.mcl_release(indices);
			vertices = indices = 0;
			ranges = null;
			vertexCount = indexedVertices = 0;
		}
	}

	/** Bind camera-relative model offsets at the shader's unique-uniform slot. Shared cameraPos must be zero.
	 * Distant terrain ordering comes from DH. Reverse its container order only for transparent terrain. */
	public void draw(long encoder, int uniqueSlot, RenderParam frame,
			EDhApiTerrainRenderPass pass, IDhApiReadOnlyList<? extends IDhApiTerrainBufferContainer> containers,
			long normal, long far, long depthState, float clip) {
		if (closed || encoder == 0) throw new IllegalStateException("DH terrain has no active Metal pass");
		normalPipeline = activePipeline = normal;
		farPipeline = far;
		// A far variant is provided only for flat, filled, back-culled terrain.
		rejectBackFaces = far != 0 && pass == EDhApiTerrainRenderPass.OPAQUE
			&& DhFaceRanges.perspective(frame.dhMvmProjMatrix);
		depth = depthState;
		fadeEnd = clip * 1.5f + 1; // includes the ±0.01 vertex displacement and float error
		try (MemoryStack stack = MemoryStack.stackPush()) {
			var model = stack.callocFloat(4);
			long address = MemoryUtil.memAddress(model);
			for (int i = 0, size = containers.size(); i < size; i++) {
				var section = containers.get(pass == EDhApiTerrainRenderPass.TRANSPARENT ? size - i - 1 : i);
				var corner = (Origin)section.getUniformContainer();
				if (!corner.valid) corner.tryUpload(section);
				modelOffset.x = (float)(corner.x - frame.exactCameraPosition.x);
				modelOffset.y = (float)(corner.y - frame.exactCameraPosition.y);
				modelOffset.z = (float)(corner.z - frame.exactCameraPosition.z);
				model.put(0, modelOffset.x).put(1, modelOffset.y).put(2, modelOffset.z);
				offsetX = modelOffset.x;
				offsetY = modelOffset.y;
				offsetZ = modelOffset.z;
				beforeBuffer.update(frame, modelOffset);
				try {
					ApiEventInjector.INSTANCE.fireAllEvents(DhApiBeforeBufferRenderEvent.class, beforeBuffer);
				} finally {
					beforeBuffer.clearLevelReferences();
				}
				MetalCalls.mc_r_bytes(encoder, uniqueSlot, address, 16);
				var buffers = switch (pass) {
					case OPAQUE -> section.getVboOpaqueWrappers();
					case OPAQUE_WITHOUT_SSAO -> section.getVboWithoutSsaoWrappers();
					case TRANSPARENT -> section.getVboTransparentWrappers();
				};
				for (var buffer : buffers) {
					if (buffer != null && buffer.getVertexCount() > 0) {
						((Buffer)buffer).draw(encoder);
						if (!logged[pass.ordinal()]) {
							logged[pass.ordinal()] = true;
							System.out.println("[mcopt] DH Metal " + pass + " indexed draw, " + buffer.getVertexCount()
								+ " vertices at " + corner.x + "," + corner.y + "," + corner.z);
						}
					}
				}
			}
		} finally {
			if (activePipeline != normal) MetalCalls.mc_r_pipeline(encoder, normal, depthState, 1, 0, 0, 0, 3);
		}
	}

	/** Call after DH has closed its VBO wrappers and stopped issuing terrain draws. */
	@Override
	public void close() {
		if (closed) return;
		closed = true;
		MetalCalls.mcl_release(sharedIndices);
		sharedIndices = 0;
		sharedQuads = 0;
	}
}
