// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.compat.dh;

import com.seibel.distanthorizons.api.interfaces.render.IDhApiRenderableBoxGroup;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.IDhApiDebugWireframeRenderer;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.IDhApiGenericRenderer;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.objects.IDhApiGenericObjectVertexBufferContainer;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import com.seibel.distanthorizons.api.objects.render.DhApiRenderableBox;
import com.seibel.distanthorizons.api.objects.render.IDebugBox;
import com.seibel.distanthorizons.core.render.RenderParam;
import com.seibel.distanthorizons.core.render.renderer.RenderableBoxGroup;
import java.awt.Color;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.function.LongSupplier;
import mcopt.metal.MetalBuffer;
import mcopt.metal.Native;
import mcopt.metal.bindings.MetalCalls;
import mcopt.metal.blaze.MetalSubmission;
import mcopt.metal.shade.ShaderSources;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** One 40-byte instance per DH box. Mesh workers build CPU data, only the render thread submits it. */
public final class DhBoxes implements IDhApiGenericRenderer, IDhApiDebugWireframeRenderer {
	private final MetalSubmission frames;
	private final DhCompositor compositor;
	private final LongSupplier lightmap;
	private long solid, wire, depth, sampler;
	private RenderParam active;
	private ByteBuffer debug = ByteBuffer.allocateDirect(40 * 256).order(ByteOrder.nativeOrder());

	public DhBoxes(MetalSubmission frames, DhCompositor compositor, LongSupplier lightmap) {
		this.frames = frames;
		this.compositor = compositor;
		this.lightmap = lightmap;
	}

	private static int cell(double x) { return (int)Math.floor(x / 16); }
	private static float local(double x) { return (float)(x - cell(x) * 16.0); }
	private static void put(ByteBuffer data, double x, double y, double z, double maxX, double maxY, double maxZ, Color color) {
		data.putInt(cell(x)).putInt(cell(y)).putInt(cell(z));
		data.putFloat(local(x)).putFloat(local(y)).putFloat(local(z));
		data.putFloat((float)(maxX-x)).putFloat((float)(maxY-y)).putFloat((float)(maxZ-z));
		data.put((byte)color.getRed()).put((byte)color.getGreen()).put((byte)color.getBlue()).put((byte)color.getAlpha());
	}

	public final class Batch implements IDhApiGenericObjectVertexBufferContainer {
		private volatile EState state = EState.NEW;
		private ByteBuffer cpu;
		private MetalBuffer gpu;
		private int count;
		private boolean closed;
		public EState getState() { return state; }
		public void setState(EState value) { state = value; }
		public synchronized void updateCpuSideVertexData(List<DhApiRenderableBox> boxes) {
			if (closed) return;
			int size = Math.multiplyExact(boxes.size(), 40);
			if (cpu == null || cpu.capacity() < size) cpu = ByteBuffer.allocateDirect(size).order(ByteOrder.nativeOrder());
			cpu.clear();
			for (var box : boxes) {
				var a = box.minPos;
				var b = box.maxPos;
				put(cpu, a.x, a.y, a.z, b.x, b.y, b.z, box.color);
			}
			cpu.flip();
		}
		public synchronized void uploadDataToGpu() {
			if (closed) return;
			var next = cpu.hasRemaining() ? MetalBuffer.upload(frames, MetalBuffer.USAGE_VERTEX, cpu.duplicate()) : null;
			if (gpu != null) gpu.close();
			gpu = next;
			count = cpu.remaining() / 40;
		}
		public synchronized void close() {
			closed = true;
			if (gpu != null) gpu.close();
			gpu = null;
			cpu = null;
			count = 0;
		}
	}

	private long pipeline(boolean lines, MemoryStack stack) {
		long ctx = frames.context();
		long err = stack.ncalloc(1, 1, 2048);
		long src = MemoryUtil.memAddress(stack.UTF8(ShaderSources.resource("dh_boxes.metal")));
		long lib = Native.libraryNew(ctx, src, err, 2048);
		if (lib == 0) throw new IllegalStateException(MemoryUtil.memUTF8(err));
		try {
			var desc = stack.ints(0, 0, 1, compositor.terrain().colorFormat(), 15, 1, 4, 5, 0, 1, 5, 0, 252, lines ? 2 : 3);
			long pso = Native.pipelineNew(ctx, lib, MemoryUtil.memAddress(stack.UTF8("projectBox")), lib,
				MemoryUtil.memAddress(stack.UTF8("boxColor")), MemoryUtil.memAddress(desc), err, 2048);
			if (pso == 0) throw new IllegalStateException(MemoryUtil.memUTF8(err));
			return pso;
		} finally { MetalCalls.mc_release(lib); }
	}
	private void draw(long storage, int count, IDhApiRenderableBoxGroup group) {
		boolean lines = group == null;
		var cam = active.exactCameraPosition;
		double x = cam.x, y = cam.y, z = cam.z;
		if (group instanceof RenderableBoxGroup g && g.positionBoxesRelativeToGroupOrigin) {
			var origin = g.getOriginBlockPos();
			x -= origin.x; y -= origin.y; z -= origin.z;
		}
		try (var stack = MemoryStack.stackPush()) {
			if (lines && wire == 0) wire = pipeline(true, stack);
			if (!lines && solid == 0) solid = pipeline(false, stack);
			if (depth == 0) depth = Native.depthStateNew(frames.context(), 6, 1);
			if (sampler == 0) sampler = MetalCalls.mc_sampler_new(frames.context(), 0, 0, 1, 1, 0, 1, 0);
			var data = stack.calloc(128);
			DhUniforms.projection(data, active.dhMvmProjMatrix, active.renderDefinition.getDepthRange(), active.renderDefinition.getDepthDirection());
			data.putInt(cell(x)).putInt(cell(y)).putInt(cell(z)).putInt(lines ? 1 : 0);
			data.putFloat(local(x)).putFloat(local(y)).putFloat(local(z)).putFloat(0);
			var s = lines ? null : group.getShading();
			if (s == null) for (int i = 0; i < 6; i++) data.putFloat(1f);
			else data.putFloat(s.north).putFloat(s.south).putFloat(s.east).putFloat(s.west).putFloat(s.top).putFloat(s.bottom);
			data.putFloat(lines ? 1 : (group.getBlockLight()+.5f)/16).putFloat(lines ? 1 : (group.getSkyLight()+.5f)/16);
			long enc = frames.encoder();
			compositor.terrain().begin(false, 0, 0, 0, 0, false, 1);
			Native.pipeline(enc, lines ? wire : solid, depth, 0, 0, 0, 0, lines ? 1 : 3);
			Native.bytes(enc, 0, MemoryUtil.memAddress(data.flip()), 128);
			Native.texture(enc, 2, lightmap.getAsLong(), sampler);
			Native.vertexBuffer(enc, 27, storage, 0);
			Native.draw(enc, lines ? 24 : 36, count, 0, 0);
		}
	}

	public void preRender(DhApiRenderParam frame) { active = (RenderParam)frame; }
	public void render(DhApiRenderParam frame, IDhApiRenderableBoxGroup group) {
		var batch = (Batch)group.getRenderVertexBufferContainer();
		synchronized (batch) { if (batch.count > 0) draw(batch.gpu.handle(), batch.count, group); }
	}
	public void postRender(DhApiRenderParam frame) { active = null; }
	public void beginRenderBatch(DhApiRenderParam frame) { preRender(frame); debug.clear(); }
	public void renderBox(IDebugBox box) {
		if (!debug.hasRemaining()) flush();
		var a = box.getMinPos();
		var b = box.getMaxPos();
		put(debug, a.x, a.y, a.z, b.x, b.y, b.z, box.getColor());
	}
	private void flush() {
		if (debug.position() == 0) return;
		int count = debug.position()/40;
		try (var gpu = MetalBuffer.upload(frames, MetalBuffer.USAGE_VERTEX, debug.flip())) { draw(gpu.handle(), count, null); }
		debug.clear();
	}
	public void endRenderBatch(DhApiRenderParam frame) { try { flush(); } finally { postRender(frame); } }
	public void close() {
		for (long h : new long[]{solid, wire, depth, sampler}) if (h != 0) frames.releaseLater(h);
		solid = wire = depth = sampler = 0;
	}
}
