// SPDX-License-Identifier: Apache-2.0
import java.nio.charset.StandardCharsets;
import java.nio.ByteBuffer;
import mcopt.metal.MetalBackend;
import mcopt.metal.bindings.MetalCalls;
import mcopt.metal.blaze.MetalSubmission;
import mcopt.metal.blaze.MetalTargets;
import mcopt.metal.blaze.TexturePixels;
import mcopt.metal.compat.dh.DhAtlas;
import org.lwjgl.system.MemoryUtil;

/** Standalone native scratch-to-atlas copies. No client, display or world. */
public final class AtlasGpuChecks {
	private static void checkDhUploads(MetalSubmission frames) {
		try (var atlas = new DhAtlas(frames.context(), frames.encoder())) {
			atlas.tryCreateOrResize(32, 16);
			atlas.beforeWriteToTexture();
			for (int i = 0; i < 2; i++) {
				ByteBuffer tile = i == 0 ? ByteBuffer.allocate(1027) : ByteBuffer.allocateDirect(1027);
				tile.position(3);
				while (tile.hasRemaining()) tile.put((byte)(i == 0 ? 64 : 201));
				tile.position(3);
				atlas.writeToTexture(tile, 16 * i, 0, 16, 16);
				CoreChecks.check(tile.position() == 3 && tile.remaining() == 1024, "DH consumed input");
			}
			atlas.afterWriteToTexture();
			long buffer = MetalCalls.mcl_shared_tracked_buffer(frames.context(), 4096);
			CoreChecks.check(buffer != 0, "DH readback buffer");
			try {
				for (int mip = 0; mip <= 4; mip++) {
					int side = 16 >> mip;
					MetalCalls.mc_blit_texture_to_buffer(frames.encoder(), atlas.texture(), mip, 0, 0, 2 * side, side, buffer, 0, 256);
					frames.drain();
					long src = MetalCalls.mc_buffer_contents(buffer);
					for (int y = 0; y < side; y++) for (int x = 0; x < 8 * side; x++)
						if (MemoryUtil.memGetByte(src + y * 256L + x) != (byte)(x < 4 * side ? 64 : 201))
							throw new AssertionError("DH mip " + mip + " at " + x + "," + y);
				}
			} finally { MetalCalls.mcl_release(buffer); }
		}
	}

	private static void checkAtlasBatches(MetalSubmission frames, boolean batch) {
		frames.drain();
		try (var targets = new MetalTargets(frames)) {
			var image = targets.image(targets.newImage());
			image.allocate(0x1908, 512, 512, 1);
			var pixels = MemoryUtil.memAlloc(1 << 20);
			try {
				long ptr = MemoryUtil.memAddress(pixels);
				long start = frames.recordingIndex(), before = MetalCalls.mc_device_allocated(frames.context());
				long[] peak = {0};
				Runnable writes = () -> {
					for (int i = 0; i < 48; i++) {
						MemoryUtil.memSet(ptr, i, pixels.capacity());
						image.upload(0, 0, 0, 512, 512, 0x1908, 0x1401, ptr, targets.unpack);
						peak[0] = Math.max(peak[0], MetalCalls.mc_device_allocated(frames.context()) - before);
					}
				};
				// Keep an early mip alive across the automatic submission boundaries.
				Runnable load = () -> {
					MemoryUtil.memSet(ptr, 73, pixels.capacity());
					image.upload(1, 0, 0, 256, 256, 0x1908, 0x1401, ptr, targets.unpack);
					if (batch) targets.loadAtlas(writes);
					else writes.run();
				};
				if (batch) {
					targets.loadAtlas(load);
					CoreChecks.check(frames.completedIndex() >= start, "no staging retirement during atlas load");
					CoreChecks.check(frames.recordingIndex() == start + 3, "unexpected atlas batch count");
				} else {
					var failure = new IllegalArgumentException("failed preparation");
					try {
						targets.loadAtlas(() -> { throw failure; });
						throw new AssertionError("swallowed preparation failure");
					}
					catch (IllegalArgumentException e) { if (e != failure) throw e; }
					load.run();
					CoreChecks.check(frames.recordingIndex() == start, "split outside atlas scope");
				}
				System.out.println("Atlas batch=" + batch + " peak device allocation delta " + peak[0]);
				for (int mip = 0; mip <= 1; mip++) {
					MemoryUtil.memSet(ptr, 0, pixels.capacity());
					image.read(frames.encoder(), frames::drain, mip, ptr, 0x1908, 0x1401, targets.pack);
					for (int i = 0; i < pixels.capacity() >> (2 * mip); i++)
						if (pixels.get(i) != (mip == 0 ? 47 : 73)) throw new AssertionError("batch mip " + mip + " byte " + i);
				}
			} finally { MemoryUtil.memFree(pixels); }
		}
	}

	private static void checkUploads(MetalSubmission frames) {
		try (var targets = new MetalTargets(frames)) {
			var pixels = MemoryUtil.memAlloc(512 * 512 * 4);
			try {
				long ptr = MemoryUtil.memAddress(pixels);
				targets.unpack.alignment(1);
				targets.pack.alignment(1);
				// Mix odd byte counts on one page. Source rows have skips and
				// padding, destination storage expands RGB8 to RGBA8.
				for (int format : new int[]{0x1903, 0x8227, 0x1907, 0x1908}) {
					int n = TexturePixels.channels(format);
					var image = targets.image(targets.newImage());
					image.allocate(format, 7, 5, 0);
					targets.unpack.rowLength(11);
					targets.unpack.skipPixels(2);
					targets.unpack.skipRows(1);
					for (int i = 0; i < 66 * n; i++) pixels.put(i, (byte)(i * 37));
					image.upload(0, 0, 0, 7, 5, format, 0x1401, ptr, targets.unpack);
					MemoryUtil.memSet(ptr, 0, 66 * n);
					image.read(frames.encoder(), frames::drain, 0, ptr, format, 0x1401, targets.pack);
					for (int y = 0; y < 5; y++) for (int x = 0; x < 7 * n; x++)
						if (pixels.get(y * 7 * n + x) != (byte)(((13 + 11 * y) * n + x) * 37))
							throw new AssertionError("upload layout " + n + " at " + x + "," + y);
				}
				targets.unpack.rowLength(0);
				targets.unpack.skipPixels(0);
				targets.unpack.skipRows(0);
				var atlas = targets.image(targets.newImage());
				atlas.allocate(0x1908, 512, 512, 3);
				long before = MetalCalls.mc_device_allocated(frames.context());
				for (int i = 0; i < 1024; i++) for (int level = 0; level < 4; level++) {
					int side = 16 >> level;
					for (int k = 0; k < side * side; k++) pixels.putInt(4 * k, 0x81000000 | level << 20 | i);
					atlas.upload(level, (i % 32) * side, (i / 32) * side, side, side, 0x1908, 0x1401, ptr, targets.unpack);
				}
				long delta = MetalCalls.mc_device_allocated(frames.context()) - before;
				System.out.println("1024 sprite uploads, four mip levels, device allocation delta " + delta);
				for (int level = 0; level < 4; level++) {
					int width = 512 >> level, side = 16 >> level;
					atlas.read(frames.encoder(), frames::drain, level, ptr, 0x1908, 0x1401, targets.pack);
					for (int y = 0; y < width; y++) for (int x = 0; x < width; x++)
						if (pixels.getInt(4 * (y * width + x)) != (0x81000000 | level << 20 | y / side * 32 + x / side))
							throw new AssertionError("packed mip " + level + " at " + x + "," + y);
				}
			} finally { MemoryUtil.memFree(pixels); }
		}
	}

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
			var pixels = MemoryUtil.memCalloc(32 * 32 * 4);
			try {
				long ptr = MemoryUtil.memAddress(pixels);
				// Change size and reload before submitting the original uploads.
				// The new texture must be distinct, then survive configuration
				// without a second allocation to enable compute writes.
				image.allocate(0x1908, 16, 16, 1);
				image.upload(0, 0, 0, 16, 16, 0x1908, 0x1401, ptr, targets.unpack);
				image.upload(1, 0, 0, 8, 8, 0x1908, 0x1401, ptr, targets.unpack);
				image.animated(frames.encoder(), own != 0, swap, true);
				long original = image.handle();
				image.allocate(0x1908, 32, 32, 2);
				long replacement = image.handle();
				CoreChecks.check(original != replacement, "in-flight atlas reused");
				int[][] expected = {new int[1024], new int[256], new int[64]};
				for (int mip = 0; mip < 3; mip++)
					image.upload(mip, 0, 0, 32 >> mip, 32 >> mip, 0x1908, 0x1401, ptr, targets.unpack);
				image.animated(frames.encoder(), own != 0, swap, true);
				CoreChecks.check(replacement == image.handle(), "extra atlas allocation during reload");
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

	private static void checkPages(MetalSubmission frames, long own) {
		try (var targets = new MetalTargets(frames)) {
			var image = targets.image(targets.newImage());
			int width = 520, height = 256;
			image.allocate(0x1908, width, height, 0);
			var pixels = MemoryUtil.memCalloc(width * height * 4);
			try {
				long ptr = MemoryUtil.memAddress(pixels);
				image.upload(0, 0, 0, width, height, 0x1908, 0x1401, ptr, targets.unpack);
				image.animated(frames.encoder(), own != 0, true, true);
				for (int i = 0; i < width * height; i++) pixels.putInt(4 * i, 0xff000000 | i);
				image.beginAnimation();
				targets.unpack.rowLength(width);
				image.upload(0, 0, 0, 512, height, 0x1908, 0x1401, ptr, targets.unpack);
				targets.unpack.skipPixels(512);
				image.upload(0, 512, 0, 8, height, 0x1908, 0x1401, ptr, targets.unpack);
				targets.unpack.skipPixels(0);
				targets.unpack.rowLength(0);
				MemoryUtil.memSet(ptr, 0, pixels.capacity());
				image.endAnimation(frames.encoder(), own);
				// Force replay onto the other atlas before reading either one back.
				image.beginAnimation();
				image.upload(0, 0, 0, 1, 1, 0x1908, 0x1401, ptr, targets.unpack);
				image.endAnimation(frames.encoder(), own);
				image.read(frames.encoder(), frames::drain, 0, ptr, 0x1908, 0x1401, targets.pack);
				for (int i = 0; i < width * height; i++)
					if (pixels.getInt(4 * i) != (i == 0 ? 0 : 0xff000000 | i))
						throw new AssertionError("multi-page sprite mismatch at " + i);
			} finally { MemoryUtil.memFree(pixels); }
		}
	}

	public static void main(String[] args) throws Exception {
		long context = MetalBackend.context();
		long own = kernels(context);
		try (var frames = new MetalSubmission(context, 2)) {
			checkUploads(frames);
			checkAtlasBatches(frames, false);
			checkAtlasBatches(frames, true);
			checkDhUploads(frames);
			for (long backend : new long[]{0, own}) for (boolean swap : new boolean[]{false, true}) check(frames, backend, swap);
			checkPages(frames, 0);
			checkPages(frames, own);
		}
		System.out.println("Verified native terrain pipelines and atlas compute/blit readback, three mips, single and alternating storage");
	}
}
