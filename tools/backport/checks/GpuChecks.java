// SPDX-License-Identifier: Apache-2.0
import java.nio.ByteBuffer;
import mcopt.metal.MetalBackend;
import mcopt.metal.bindings.MetalCalls;
import mcopt.metal.blaze.MetalAttachments;
import mcopt.metal.blaze.MetalSubmission;
import mcopt.metal.compat.dh.DhGeometry;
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
		     var dh = new DhGeometry(context);
		     var mesh = dh.createBuffer()) {
			for (int width : new int[]{8, 15, 1, 8}) {
				target.resize(width, 7);
				target.begin(true, 1, 0, 1, 1, true, 0.75);
				pixels(target, frames, readback, width - 1, 6);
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
			System.out.println("Passed Metal JNI allocation, replacement, clear/readback, submission and retirement.");
		} finally {
			MetalCalls.mcl_release(readback);
		}
	}
}
