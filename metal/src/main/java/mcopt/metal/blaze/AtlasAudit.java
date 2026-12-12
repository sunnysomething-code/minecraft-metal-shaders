// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryUtil;

/** Diagnostic only. Compare the complete mip chain against applying the tickers' CPU pixels in order. */
final class AtlasAudit {
	private static final int HASH = Integer.getInteger("mcopt.own.int.animHash", 0);
	private static final int[] INTERVALS = {
		Integer.getInteger("mcopt.own.int.animVerify", 0), Integer.getInteger("mcopt.own.int.animVerifyCopy", 0),
		Integer.getInteger("mcopt.own.int.onePassVerify", 0), Integer.getInteger("mcopt.own.int.onePassVerifyCopy", 0),
		Integer.getInteger("mcopt.metal.atlasDoubleVerify", 0)
	};
	static final boolean ENABLED = HASH > 0 || java.util.Arrays.stream(INTERVALS).anyMatch(n -> n > 0);

	private final BlazeTexture image;
	private final MetalSubmission frames;
	private final ByteBuffer[] expected;
	private final TexturePixels pack = new TexturePixels();
	private ByteBuffer readback;
	private int tick;
	private boolean verify;

	AtlasAudit(BlazeTexture image, MetalSubmission frames, int levels) {
		this.image = image;
		this.frames = frames;
		expected = new ByteBuffer[levels];
	}

	private ByteBuffer read(int mip) {
		int size = Math.max(1, image.width() >> mip) * Math.max(1, image.height() >> mip) * 4;
		if (readback == null) readback = BufferUtils.createByteBuffer(image.width() * image.height() * 4);
		readback.clear().limit(size);
		image.read(frames.encoder(), frames::drain, mip, MemoryUtil.memAddress(readback), 0x1908, 0x1401, pack);
		return readback;
	}

	void begin() {
		tick++;
		verify = false;
		for (int n : INTERVALS) if (n > 0 && tick % n == 0) verify = true;
		if (!verify) return;
		for (int i = 0; i < expected.length; i++) {
			var pixels = read(i);
			if (expected[i] == null) expected[i] = BufferUtils.createByteBuffer(pixels.remaining());
			expected[i].clear().put(pixels).flip();
		}
	}

	void write(int level, int x, int y, int w, int h, long src, long pitch, int channels) {
		if (!verify) return;
		int width = Math.max(1, image.width() >> level);
		long dst = MemoryUtil.memAddress(expected[level]) + 4L * (y * width + x);
		for (int i = 0; i < h; i++) TexturePixels.copy(src + pitch * i, dst + 4L * i * width, w, channels, channels, 4, 4);
	}

	void end() {
		boolean hash = HASH > 0 && tick % HASH == 0;
		if (!verify && !hash) return;
		long value = 1;
		for (int i = 0; i < expected.length; i++) {
			var pixels = read(i);
			if (verify) {
				int mismatch = expected[i].mismatch(pixels);
				if (mismatch >= 0) throw new IllegalStateException("Animation tick " + tick + " mip " + i + " byte " + mismatch);
			}
			if (hash) value = 31 * value + pixels.hashCode();
		}
		System.out.printf("mcopt atlas %dx%d tick %d verified=%s hash=%x%n", image.width(), image.height(), tick, verify, value);
	}
}
