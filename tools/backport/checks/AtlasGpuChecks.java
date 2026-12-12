// SPDX-License-Identifier: Apache-2.0
import java.nio.charset.StandardCharsets;
import mcopt.metal.MetalBackend;
import mcopt.metal.bindings.MetalCalls;
import mcopt.metal.blaze.MetalSubmission;
import mcopt.metal.blaze.MetalTargets;
import org.lwjgl.system.MemoryUtil;

/** Standalone native scratch-to-atlas copies. No client, display or world. */
public final class AtlasGpuChecks {
	private static long kernels(long context) throws Exception {
		try (var resource = AtlasGpuChecks.class.getResourceAsStream("/mcopt/own/terrain.metal")) {
			var source = MemoryUtil.memUTF8("#define OWN_EXACT_POS 1\n#define OWN_QREC 1\n" +
				new String(resource.readAllBytes(), StandardCharsets.UTF_8));
			var error = MemoryUtil.memCalloc(4096);
			try {
				long own = MetalCalls.mco_new(context, MemoryUtil.memAddress(source), 1, 0, 0, MemoryUtil.memAddress(error), error.capacity());
				CoreChecks.check(own != 0, "Native terrain library " + MemoryUtil.memUTF8(MemoryUtil.memAddress(error)));
				CoreChecks.check(MetalCalls.mco_anim_kernel_ready(own) != 0, "anim_copy pipeline");
				return own;
			} finally {
				MemoryUtil.memFree(source);
				MemoryUtil.memFree(error);
			}
		}
	}

	private static void check(MetalSubmission frames, long own, boolean swap) {
		try (var targets = new MetalTargets(frames)) {
			var image = targets.image(targets.newImage());
			image.allocate(0x1908, 32, 32, 2);
			var pixels = MemoryUtil.memCalloc(32 * 32 * 4);
			try {
				long ptr = MemoryUtil.memAddress(pixels);
				int[][] expected = {new int[1024], new int[256], new int[64]};
				for (int mip = 0; mip < 3; mip++)
					image.upload(mip, 0, 0, 32 >> mip, 32 >> mip, 0x1908, 0x1401, ptr, targets.unpack);
				image.animated(frames.encoder(), own != 0, swap, true);
				for (int tick = 0; tick < 6; tick++) {
					long old = image.handle();
					image.beginAnimation();
					for (int i = 0; i < (tick == 0 ? 600 : tick == 3 ? 0 : 3); i++) {
						int mip = i % 3, width = 32 >> mip;
						int pos = (tick * 10 + i / 3) % expected[mip].length;
						if (tick == 0 && i / 3 >= expected[mip].length) continue;
						int rgba = 0x8110fe00 + tick * 0x01000000 + i;
						MemoryUtil.memPutInt(ptr, rgba);
						image.upload(mip, pos % width, pos / width, 1, 1, 0x1908, 0x1401, ptr, targets.unpack);
						expected[mip][pos] = rgba;
					}
					image.endAnimation(frames.encoder(), own);
					CoreChecks.check((old != image.handle()) == (swap && tick != 3), "atlas swap");
					if (tick == 2) {
						MemoryUtil.memPutInt(ptr, 0x12345678);
						image.upload(0, 20, 0, 1, 1, 0x1908, 0x1401, ptr, targets.unpack);
						expected[0][20] = 0x12345678;
					}
					for (int mip = 0; mip < 3; mip++) {
						image.read(frames.encoder(), frames::drain, mip, ptr, 0x1908, 0x1401, targets.pack);
						for (int i = 0; i < expected[mip].length; i++)
							if (MemoryUtil.memGetInt(ptr + 4L * i) != expected[mip][i])
								throw new AssertionError("atlas mismatch at " + tick + "/" + mip + "/" + i);
					}
				}
			} finally { MemoryUtil.memFree(pixels); }
		}
	}

	public static void main(String[] args) throws Exception {
		long context = MetalBackend.context();
		long own = kernels(context);
		try (var frames = new MetalSubmission(context, 2)) {
			for (long backend : new long[]{0, own}) for (boolean swap : new boolean[]{false, true}) check(frames, backend, swap);
		}
		System.out.println("Verified native terrain pipelines and atlas compute/blit readback, three mips, single and alternating storage");
	}
}
