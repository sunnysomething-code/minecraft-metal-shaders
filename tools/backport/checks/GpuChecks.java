// SPDX-License-Identifier: Apache-2.0
import java.nio.ByteBuffer;
import mcopt.metal.MetalBackend;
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

	public static void main(String[] args) {
		long context = MetalBackend.context();
		long readback = MetalCalls.mcl_shared_tracked_buffer(context, 8192);
		CoreChecks.check(readback != 0, "GPU readback allocation");
		try (var frames = new MetalSubmission(context, 2);
		     var target = new MetalAttachments(context, frames.encoder(), true);
		     var targets = new MetalTargets(context, frames.encoder());
		     var dh = new DhGeometry(context);
		     var mesh = dh.createBuffer();
		     var atlas = new DhAtlas(context, frames.encoder())) {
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
			CoreChecks.check(mesh.getVertexCount() == 8, "DH mesh replacement");
			for (int i = 0; i < 6; i++) {
				target.begin(true, 1, 0, 1, 1, true, 0.75);
				frames.submit(0, 2);
			}
			target.resize(3, 4);
			frames.drain();
			System.out.println("Passed Metal JNI framebuffer checks, DH atlas mip readback and six original DH Metal pipelines.");
		} finally {
			MetalCalls.mcl_release(readback);
		}
	}
}
