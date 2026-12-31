// SPDX-License-Identifier: Apache-2.0
import java.nio.ByteBuffer;
import mcopt.metal.MetalBackend;
import mcopt.metal.MetalBuffer;
import mcopt.metal.MetalTransientMemory;
import mcopt.metal.bindings.MetalCalls;
import mcopt.metal.blaze.MetalAttachments;
import mcopt.metal.blaze.MetalSubmission;
import mcopt.metal.blaze.MetalTargets;
import mcopt.metal.compat.dh.DhGeometry;
import mcopt.metal.compat.dh.DhAtlas;
import mcopt.metal.compat.dh.DhTerrainPipelines;
import org.lwjgl.system.MemoryUtil;

/** Exercises the actual JNI ABI and Metal command buffers without creating any application window. */
public final class GpuChecks {
	private static void pixels(MetalAttachments target, MetalSubmission frames, long readback, int x, int y) {
		int pitch = 256, width = target.width(), height = target.height();
		MetalCalls.mc_blit_texture_to_buffer(frames.encoder(), target.color(), 0, 0, 0, width, height, readback, 0, pitch);
		MetalCalls.mc_blit_texture_to_buffer(frames.encoder(), target.depth(), 0, 0, 0, width, height, readback, 4096, pitch);
		frames.drain();
		long p = MetalCalls.mc_buffer_contents(readback) + (long)pitch * y + x * 4L;
		CoreChecks.check(Byte.toUnsignedInt(MemoryUtil.memGetByte(p)) == 255 && MemoryUtil.memGetByte(p + 1) == 0
			&& Byte.toUnsignedInt(MemoryUtil.memGetByte(p + 2)) == 255 && Byte.toUnsignedInt(MemoryUtil.memGetByte(p + 3)) == 255, "MTL color clear/readback");
		CoreChecks.close(MemoryUtil.memGetFloat(p + 4096), 0.25f);
	}

	private static void checkSampler(mcopt.metal.blaze.BlazeTexture tex) {
		tex.parameter(10241, 9987);
		tex.parameter(10240, 9729);
		tex.parameter(10242, 33071);
		CoreChecks.check(tex.sampler() != 0 && tex.sampler() == tex.sampler(), "material sampler caching");
	}

	private static void checkSharedBuffers(MetalSubmission frames, long readback) {
		var input = ByteBuffer.wrap(new byte[]{0, 11, 22, 33, 44, 55});
		input.position(1);
		var source = MetalBuffer.upload(frames, MetalBuffer.USAGE_COPY_SRC, input);
		CoreChecks.check(input.position() == 1 && source.size() == 5 && MetalCalls.mc_buffer_length(source.handle()) == 16, "padded shared upload");
		try (source; var mapping = source.slice(1, 3).slice(1, 1).map(true, false)) {
			CoreChecks.check(mapping.data().get(0) == 33 && mapping.data().isReadOnly(), "nested mapped slice");
			try {
				source.slice(Long.MAX_VALUE, 1);
				throw new AssertionError("Overflowing slice accepted");
			} catch (IndexOutOfBoundsException expected) {}
			MetalCalls.mc_blit_buffer(frames.encoder(), source.handle(), 0, readback, 0, 4);
			source.close();
			frames.submit(0, 1);
		}
		frames.drain();
		long bytes = MetalCalls.mc_buffer_contents(readback);
		CoreChecks.check(MemoryUtil.memGetByte(bytes) == 11 && MemoryUtil.memGetByte(bytes + 3) == 44, "closed in-flight buffer retained until retirement");
	}

	private static void checkTransientMemory(MetalSubmission frames, long readback) {
		try (var memory = new MetalTransientMemory(frames)) {
			var input = ByteBuffer.wrap(new byte[]{0, 11, 22, 33, 44}).position(1);
			var first = memory.uploadGpu(input, 1, MetalBuffer.USAGE_COPY_SRC);
			var aligned = memory.uploadGpu(input, 16, MetalBuffer.USAGE_COPY_SRC);
			long firstPage = first.buffer().handle();
			CoreChecks.check(input.position() == 1 && aligned.offset() == 16 && aligned.buffer().handle() == firstPage,
				"positioned transient upload with aligned suballocation");
			MetalCalls.mc_blit_buffer(frames.encoder(), firstPage, aligned.offset(), readback, 0, 4);
			long submitted = frames.recordingIndex();
			frames.submit(0, 1);
			CoreChecks.check(first.buffer().isClosed(), "transient slices expire at submit");
			var inFlight = memory.uploadGpu(input, 16, MetalBuffer.USAGE_COPY_SRC);
			CoreChecks.check(inFlight.buffer().handle() != firstPage, "in-flight transient page is unavailable");
			CoreChecks.check(frames.await(submitted, -1), "first transient page retired");
			long bytes = MetalCalls.mc_buffer_contents(readback);
			CoreChecks.check(MemoryUtil.memGetByte(bytes) == 11 && MemoryUtil.memGetByte(bytes + 3) == 44, "transient upload readback");
			var large = memory.allocateGpuMapped(1L << 20, 16, MetalBuffer.USAGE_COPY_SRC);
			try (large) {
				CoreChecks.check(large.slice().buffer().handle() == firstPage, "retired transient page reused");
			}
		}
		frames.drain();
	}

	private static void checkLightmapUploads(MetalSubmission frames, MetalTargets targets, long readback) {
		int id = targets.newImage();
		targets.bindTexture(id);
		var lightmap = targets.currentImage();
		lightmap.allocate(0x1908, 2, 1, 0);
		try (var stack = org.lwjgl.system.MemoryStack.stackPush()) {
			long first = lightmap.handle(), sampler = lightmap.sampler();
			long source = MemoryUtil.memAddress(stack.ints(0xff123456, 0xff123456));
			lightmap.upload(0, 0, 0, 2, 1, 0x1908, 0x1401, source, targets.unpack);
			MetalCalls.mc_blit_texture_to_buffer(frames.encoder(), first, 0, 0, 0, 2, 1, readback, 0, 256);
			targets.doubleBufferUploads(id);
			source = MemoryUtil.memAddress(stack.ints(0xffabcdef, 0xffabcdef));
			lightmap.upload(0, 0, 0, 2, 1, 0x1908, 0x1401, source, targets.unpack);
			long second = targets.texture(id);
			CoreChecks.check(first != second && sampler == lightmap.sampler(), "lightmap swaps storage behind the same texture name");
			lightmap.upload(0, 1, 0, 1, 1, 0x1908, 0x1401,
				MemoryUtil.memAddress(stack.ints(0xff234567)), targets.unpack);
			CoreChecks.check(second == lightmap.handle(), "partial lightmap update keeps the current storage");
			MetalCalls.mc_blit_texture_to_buffer(frames.encoder(), second, 0, 0, 0, 2, 1, readback, 256, 256);
			lightmap.upload(0, 0, 0, 2, 1, 0x1908, 0x1401, source, targets.unpack);
			CoreChecks.check(targets.texture(id) == first, "lightmap reuses the spare storage");
			targets.deleteImage(id);
			frames.drain();
			long bytes = MetalCalls.mc_buffer_contents(readback);
			CoreChecks.check(MemoryUtil.memGetInt(bytes) == 0xff123456
				&& MemoryUtil.memGetInt(bytes + 256) == 0xffabcdef
				&& MemoryUtil.memGetInt(bytes + 260) == 0xff234567, "lightmap storage readback across swaps and a partial update");
		} finally {
			targets.deleteImage(id);
		}
	}

	private static void checkFaceRanges(DhGeometry.Buffer mesh) throws ReflectiveOperationException {
		var field = mesh.getClass().getDeclaredField("ranges");
		field.setAccessible(true);
		var hidden = field.getType().getDeclaredMethod("hidden", float.class, float.class, float.class);
		var end = field.getType().getDeclaredMethod("end", int.class);
		hidden.setAccessible(true);
		end.setAccessible(true);
		var data = ByteBuffer.allocateDirect(3 + 6 * 64).order(java.nio.ByteOrder.nativeOrder());
		data.position(3);
		// Opposite windings for each axis. Leave the sign bit of every face tag clear.
		for (int dir = 0; dir < 6; dir++) {
			int axis = dir / 2;
			for (int k = 0; k < 4; k++) {
				int j = (dir & 1) == 0 ? (4 - k) % 4 : k;
				int base = 3 + dir * 64 + k * 16;
				data.putChar(base + axis * 2, (char) 8);
				data.putChar(base + (axis + 1) % 3 * 2, (char) (j == 1 || j == 2 ? 2 : 0));
				data.putChar(base + (axis + 2) % 3 * 2, (char) (j >= 2 ? 1 : 0));
				data.put(base + 13, (byte) ((axis + 2) % 3 * 2));
			}
		}
		mesh.uploadVertexBuffer(data.asReadOnlyBuffer(), 24);
		var faces = field.get(mesh);
		CoreChecks.check(data.position() == 3 && faces != null, "DH grouped faces");
		CoreChecks.check((int) hidden.invoke(faces, 0f, -16f, -8f) == 6, "DH X+ and Y- back-facing, edge-on Z");
		CoreChecks.check((int) hidden.invoke(faces, -16f, 0f, 0f) == 41, "DH X-, Y+, Z+ back-facing");
		CoreChecks.check((int) hidden.invoke(faces, -10f, -6f, -8f) == 0, "DH conservative camera margin");
		for (int i = 0; i < 6; i++)
			CoreChecks.check((int) end.invoke(faces, i) == 6 * (i + 1), "DH face index offset");
		data.put(3 + 7, (byte) 1);
		mesh.uploadVertexBuffer(data, 24);
		CoreChecks.check(field.get(mesh) == null, "DH non-planar micro offsets retain original draw");
		data.put(3 + 7, (byte) 0).putChar(3, (char) 9);
		mesh.uploadVertexBuffer(data, 24);
		CoreChecks.check(field.get(mesh) == null, "DH sloped geometry retains original draw");
	}

	// Identical input for native back-face culling alone and software range
	// rejection followed by the same native culling. Both visible runs start
	// at nonzero index offsets. Blue back faces must never replace red/green.
	private static void checkRangedDraw(MetalSubmission frames, MetalAttachments target, long readback)
			throws ReflectiveOperationException {
		long context = frames.context(), library = 0, pipeline = 0, depth = 0;
		try (var stack = org.lwjgl.system.MemoryStack.stackPush();
		     var dh = new DhGeometry(context); var mesh = dh.createBuffer()) {
			long error = stack.ncalloc(1, 4096, 1);
			var code = stack.UTF8("""
				#include <metal_stdlib>
				using namespace metal;
				struct In {ushort3 p [[attribute(0)]]; float4 color [[attribute(2)]];};
				struct V {float4 p [[position]]; float4 color;};
				vertex V vs(In v [[stage_in]]) {
					float3 p = float3(v.p) - float3(4,2,12);
					return {float4(p.x,-p.y,2,-p.z),v.color};
				}
				fragment float4 fs(V v [[stage_in]]) {return v.color;}
				""");
			library = MetalCalls.mc_library_new(context, MemoryUtil.memAddress(code), error, 4096);
			if (library == 0) throw new AssertionError(MemoryUtil.memUTF8(error));
			var desc = stack.callocInt(37);
			DhGeometry.writeLayout(desc);
			desc.put(1).put(target.colorFormat()).put(15).put(0).position(35);
			desc.put(252).put(3).flip();
			pipeline = MetalCalls.mc_pipeline_new(context, library, MemoryUtil.memAddress(stack.UTF8("vs")),
				library, MemoryUtil.memAddress(stack.UTF8("fs")), MemoryUtil.memAddress(desc), error, 4096);
			if (pipeline == 0) throw new AssertionError(MemoryUtil.memUTF8(error));
			depth = MetalCalls.mc_depth_state_new(context, 4, 1);
			var vertices = stack.calloc(256);
			for (int q = 0; q < 4; q++) for (int k = 0; k < 4; k++) {
				int j = (q & 1) == 0 ? (4 - k) % 4 : k;
				int x = (q / 2) * 4 + (j == 1 || j == 2 ? 4 : 0);
				vertices.putShort((short)x).putShort((short)(j >= 2 ? 4 : 0)).putInt(8)
					.putInt((q & 1) == 0 ? 0xffff0000 : q == 1 ? 0xff0000ff : 0xff00ff00)
					.putInt(2 << 8);
			}
			mesh.uploadVertexBuffer(vertices.flip(), 16);
			var offset = DhGeometry.class.getDeclaredField("offsetZ");
			var enabled = DhGeometry.class.getDeclaredField("rejectBackFaces");
			var draw = mesh.getClass().getDeclaredMethod("draw", long.class);
			offset.setAccessible(true);
			enabled.setAccessible(true);
			draw.setAccessible(true);
			offset.setFloat(dh, -12f);
			target.resize(32, 16);
			for (int version = 0; version < 2; version++) {
				enabled.setBoolean(dh, version != 0);
				target.begin(true, 0, 0, 0, 0, true, 1);
				MetalCalls.mc_r_pipeline(frames.encoder(), pipeline, depth, 1, 0, 0, 0, 3);
				draw.invoke(mesh, frames.encoder());
				MetalCalls.mc_blit_texture_to_buffer(frames.encoder(), target.color(), 0, 0, 0, 32, 16,
					readback, version * 4096, 256);
			}
			frames.drain();
			long p = MetalCalls.mc_buffer_contents(readback);
			for (int y = 0; y < 16; y++) for (int x = 0; x < 32; x++) {
				long pixel = p + 256 * y + 4 * x;
				int expected = y < 4 || y >= 12 ? 0 : x < 16 ? 0xff0000ff : 0xff00ff00;
				CoreChecks.check(MemoryUtil.memGetInt(pixel) == expected && MemoryUtil.memGetInt(pixel + 4096) == expected,
					"DH Metal face range winding and draw offsets");
			}
		} finally {
			MetalCalls.mc_release(depth);
			MetalCalls.mc_release(pipeline);
			MetalCalls.mc_release(library);
		}
	}

	private static void checkQuadSharing(DhGeometry dh, DhGeometry.Buffer mesh) throws ReflectiveOperationException {
		checkFaceRanges(mesh);
		var outside = mesh.getClass().getDeclaredMethod("beyondFade", float.class, float.class, float.class);
		outside.setAccessible(true);
		CoreChecks.check((boolean) outside.invoke(mesh, 202f, 0f, 201f), "far positive X");
		CoreChecks.check(!(boolean) outside.invoke(mesh, 201f, 0f, 201f), "fade margin");
		var vertices = ByteBuffer.allocate(131).order(java.nio.ByteOrder.nativeOrder());
		vertices.position(3);
		vertices.putShort(3 + 7 * 16, (short)65535).putShort(3 + 4, (short)64);
		mesh.uploadVertexBuffer(vertices, 8);
		CoreChecks.check(vertices.position() == 3 && !(boolean) outside.invoke(mesh, -500f, -265f, 201f), "unsigned mesh spans fade");
		CoreChecks.check((boolean) outside.invoke(mesh, -500f, -266f, 201f), "far negative Z");
		mesh.uploadVertexBuffer(ByteBuffer.allocateDirect(128), 8);
		CoreChecks.check((boolean) outside.invoke(mesh, -500f, 0f, 201f), "bounds replaced with mesh");
		var indices = mesh.getClass().getDeclaredField("indices");
		indices.setAccessible(true);
		var shared = DhGeometry.class.getDeclaredMethod("sharedIndexBuffer", int.class);
		shared.setAccessible(true);
		int[] reference = {0, 1, 2, 2, 3, 0, 4, 5, 6, 6, 7, 4};
		var data = ByteBuffer.allocateDirect(60).order(java.nio.ByteOrder.nativeOrder());
		data.position(4).limit(52);
		data.asIntBuffer().put(reference);
		mesh.uploadIndexBuffer(data.asReadOnlyBuffer(), 8);
		CoreChecks.check(indices.getLong(mesh) == 0, "DH standard topology shared");
		long handle = (long) shared.invoke(dh, 2);
		long address = MetalCalls.mc_buffer_contents(handle);
		for (int i = 0; i < reference.length; i++)
			CoreChecks.check(MemoryUtil.memGetInt(address + i * 4L) == reference[i], "DH shared quad data");
		CoreChecks.check((long) shared.invoke(dh, 1) == handle, "DH smaller mesh reuses prefix");
		data.putInt(48, 5);
		mesh.uploadIndexBuffer(data, 8);
		long custom = indices.getLong(mesh);
		CoreChecks.check(custom != 0 && MemoryUtil.memGetInt(MetalCalls.mc_buffer_contents(custom) + 44) == 5,
			"DH last-index difference preserved");
		data.putInt(48, 4);
		mesh.uploadIndexBuffer(data, 8);
		CoreChecks.check(indices.getLong(mesh) == 0 && data.position() == 4 && data.limit() == 52,
			"DH custom to shared replacement and source range");
	}

	public static void main(String[] args) throws java.io.IOException, ReflectiveOperationException {
		long context = MetalBackend.context();
		long readback = MetalCalls.mcl_shared_tracked_buffer(context, 8192);
		CoreChecks.check(readback != 0, "GPU readback allocation");
		try (var frames = new MetalSubmission(context, 2);
		     var target = new MetalAttachments(frames, true);
		     var targets = new MetalTargets(frames);
		     var dh = new DhGeometry(context);
		     var mesh = dh.createBuffer();
		     var atlas = new DhAtlas(context, frames.encoder())) {
			try (var mipTexture = mcopt.metal.MetalTexture.create(frames, "mip-view", mcopt.metal.MetalFormat.RGBA8_UNORM, 16, 8, 1, 4,
				mcopt.metal.MetalTexture.USAGE_TEXTURE_BINDING, false); var view = mipTexture.view(1, 2)) {
				CoreChecks.check(view.getWidth(0) == 8 && view.getHeight(1) == 2 && view.texture() == mipTexture, "native mip view dimensions");
				try { mipTexture.view(3, 2); throw new AssertionError("Out of range mip view"); }
				catch (IndexOutOfBoundsException expected) {}
				mipTexture.close();
				CoreChecks.check(view.isClosed(), "view invalidated by texture closure");
			}
			checkSharedBuffers(frames, readback);
			checkTransientMemory(frames, readback);
			BlazeGpuChecks.draw(frames, targets, readback);
			checkLightmapUploads(frames, targets, readback);
			// Ordinary game image upload: cropped RGB source with row padding into the RGBA atlas, copied back synchronously.
			int imageId = targets.newImage();
			targets.bindTexture(imageId);
			var gameImage = targets.currentImage();
			gameImage.allocate(0x1908, 8, 8, 2);
			targets.unpack.rowLength(5);
			targets.unpack.alignment(4);
			targets.unpack.skipPixels(1);
			targets.unpack.skipRows(1);
			try (var stack = org.lwjgl.system.MemoryStack.stackPush()) {
				var src = stack.calloc(64);
				for (int y = 0; y < 2; y++) for (int x = 0; x < 3; x++) {
					int i = (y + 1) * 16 + (x + 1) * 3;
					src.put(i, (byte)(10 + x)).put(i + 1, (byte)(20 + y)).put(i + 2, (byte)30);
				}
				gameImage.upload(1, 1, 1, 3, 2, 0x1907, 0x1401, MemoryUtil.memAddress(src), targets.unpack);
				checkSampler(gameImage);
				var dst = stack.calloc(64);
				gameImage.read(frames.encoder(), frames::drain, 1, MemoryUtil.memAddress(dst), 0x1908, 0x1401, targets.pack);
				for (int y = 0; y < 2; y++) for (int x = 0; x < 3; x++) {
					int i = (y + 1) * 16 + (x + 1) * 4;
					CoreChecks.check(dst.get(i) == 10 + x && dst.get(i + 1) == 20 + y && dst.get(i + 2) == 30 && dst.get(i + 3) == -1, "cropped RGB atlas upload");
				}
			}
			targets.deleteImage(imageId);
			ShaderChecks.register();
			try (var terrain = new DhTerrainPipelines(context)) {
				for (int format : new int[]{70, 92, 115}) terrain.prepare(format);
			}
			atlas.tryCreateOrResize(32, 32);
			atlas.beforeWriteToTexture();
			ByteBuffer tile = ByteBuffer.allocate(16 * 16 * 4);
			while (tile.hasRemaining()) tile.put((byte)200);
			atlas.writeToTexture(tile.flip(), 16, 0, 16, 16);
			atlas.afterWriteToTexture();
			MetalCalls.mc_blit_texture_to_buffer(frames.encoder(), atlas.texture(), 4, 1, 0, 1, 1, readback, 0, 256);
			frames.drain();
			CoreChecks.check(Byte.toUnsignedInt(MemoryUtil.memGetByte(MetalCalls.mc_buffer_contents(readback))) == 200, "DH filtered mip readback");
			for (int width : new int[]{8, 15, 1, 8}) {
				target.resize(width, 7);
				target.begin(true, 1, 0, 1, 1, true, 0.75);
				pixels(target, frames, readback, width - 1, 6);
			}
			// A scissored single-channel clear must leave depth, alpha and neighbouring pixels unchanged.
			var named = targets.create(true, 8, 7);
			targets.bind(0x8D40, named.framebuffer);
			targets.clearColor(1, 0, 1, 1);
			targets.clearDepth(0.75);
			targets.clear(0x4100);
			targets.colorMask(false, true, false, false);
			targets.clearColor(0, 1, 0, 0);
			targets.depthMask(false);
			targets.scissorBox(2, 1, 3, 4);
			targets.scissor(true);
			targets.clear(0x4100);
			pixels(named.attachments, frames, readback, 0, 0);
			long p = MetalCalls.mc_buffer_contents(readback) + 256 + 2 * 4;
			for (int channel = 0; channel < 4; channel++)
				CoreChecks.check(Byte.toUnsignedInt(MemoryUtil.memGetByte(p + channel)) == 255, "masked clear");
			CoreChecks.close(MemoryUtil.memGetFloat(p + 4096), 0.25f);
			// Sample an asymmetric depth pattern through both the native blit and the resampling pipeline.
			targets.depthMask(true);
			targets.clearDepth(0.5);
			targets.clear(0x100);
			for (int width : new int[]{8, 16}) {
				target.resize(width, 7);
				target.copyDepthFrom(named.attachments);
				MetalCalls.mc_blit_texture_to_buffer(frames.encoder(), target.depth(), 0, 0, 0, width, 7, readback, 0, 256);
				frames.drain();
				long row = MetalCalls.mc_buffer_contents(readback) + 256;
				CoreChecks.close(MemoryUtil.memGetFloat(row), 0.25f);
				CoreChecks.close(MemoryUtil.memGetFloat(row + width), 0.5f);
			}
			mesh.uploadVertexBuffer(ByteBuffer.allocate(64), 4);
			mesh.uploadVertexBuffer(ByteBuffer.allocateDirect(128), 8);
			mesh.uploadIndexBuffer(ByteBuffer.allocate(48), 8);
			checkQuadSharing(dh, mesh);
			checkRangedDraw(frames, target, readback);
			CoreChecks.check(mesh.getVertexCount() == 8, "DH mesh replacement");
			for (int i = 0; i < 6; i++) {
				target.begin(true, 1, 0, 1, 1, true, 0.75);
				frames.submit(0, 2);
			}
			target.resize(3, 4);
			frames.drain();
			System.out.println("Passed Metal JNI framebuffer checks, DH atlas mip readback and nine DH Metal pipelines.");
			BlazeShaderChecks.verify(frames);
		} finally {
			MetalCalls.mcl_release(readback);
		}
	}
}
