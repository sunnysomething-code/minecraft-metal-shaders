// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import mcopt.metal.bindings.MetalCalls;

/** One named, sampled Blaze3D texture. Sampler settings survive image replacement and storage is owned by the name. */
public final class BlazeTexture implements AutoCloseable {
	private final long context;
	private final TextureUploads uploads;
	private long texture, sampler;
	private int width, height, levels, channels, bytes;
	private int min = 9986, mag = 9729, wrapS = 10497, wrapT = 10497, maxLevel = 1000;
	private float maxLod = 1000f;

	BlazeTexture(long context, TextureUploads uploads) { this.context = context; this.uploads = uploads; }

	public void allocate(int format, int w, int h, int lastMip) {
		if (w < 1 || h < 1 || w > 16384 || h > 16384 || lastMip < 0 || lastMip >= 32 - Integer.numberOfLeadingZeros(Math.max(w, h)))
			throw new IllegalArgumentException("Invalid texture size or mip count");
		int count = TexturePixels.channels(format);
		int metalFormat = switch (count) { case 1 -> 10; case 2 -> 30; default -> 70; };
		long next = MetalCalls.mc_texture_new(context, metalFormat, w, h, 1, lastMip + 1, 1, 0);
		if (next == 0) throw new OutOfMemoryError("Metal texture allocation failed for " + w + " x " + h);
		MetalCalls.mc_release(texture);
		texture = next;
		width = w; height = h; levels = lastMip + 1; channels = count; bytes = count == 3 ? 4 : count;
		parameter(33085, lastMip);
		parameter(33083, lastMip);
	}

	private void check(int level, int x, int y, int w, int h) {
		if (texture == 0 || level < 0 || level >= levels || x < 0 || y < 0 || w < 0 || h < 0 ||
			w > Math.max(1, width >> level) - x || h > Math.max(1, height >> level) - y)
			throw new IllegalArgumentException("Image rectangle outside allocated Metal mip");
	}

	public void upload(int level, int x, int y, int w, int h, int format, int type, long source, TexturePixels unpack) {
		check(level, x, y, w, h);
		if (type != 0x1401 || source == 0) throw new IllegalArgumentException("Expected unsigned-byte texture data");
		int n = TexturePixels.channels(format);
		uploads.upload(texture, level, x, y, w, h, source + unpack.start(w, n), unpack.pitch(w, n), n, bytes, channels);
	}

	public void read(long encoder, Runnable drain, int level, long dest, int format, int type, TexturePixels pack) {
		check(level, 0, 0, 0, 0);
		if (type != 0x1401 || dest == 0) throw new IllegalArgumentException("Expected unsigned-byte readback buffer");
		int n = TexturePixels.channels(format), w = Math.max(1, width >> level), h = Math.max(1, height >> level);
		int pitch = (w * bytes + 255) & ~255;
		long buffer = MetalCalls.mcl_shared_tracked_buffer(context, (long)pitch * h);
		if (buffer == 0) throw new OutOfMemoryError("Cannot allocate Metal texture readback");
		try {
			MetalCalls.mc_blit_texture_to_buffer(encoder, texture, level, 0, 0, w, h, buffer, 0, pitch);
			drain.run(); // A synchronous NativeImage download returns completed pixels to its caller.
			long src = MetalCalls.mc_buffer_contents(buffer), dst = dest + pack.start(w, n), stride = pack.pitch(w, n);
			for (int i = 0; i < h; i++)
				TexturePixels.copy(src + (long)i * pitch, dst + i * stride, w, bytes, channels, n, n);
		} finally {
			MetalCalls.mcl_release(buffer);
		}
	}

	public void parameter(int param, float value) {
		int v = (int)value;
		switch (param) {
			case 10241 -> { if (min == v) return; min = v; }
			case 10240 -> { if (mag == v) return; mag = v; }
			case 10242 -> { if (wrapS == v) return; wrapS = v; }
			case 10243 -> { if (wrapT == v) return; wrapT = v; }
			case 33085 -> { if (maxLevel == v) return; maxLevel = v; }
			case 33083 -> { if (maxLod == value) return; maxLod = value; }
			case 33082, 34049 -> {
				if (value != 0) throw new IllegalArgumentException("Unsupported nonzero texture minimum LOD or bias");
				return;
			}
			default -> throw new IllegalArgumentException("Unsupported texture parameter " + param);
		}
		MetalCalls.mc_release(sampler);
		sampler = 0;
	}

	private static int address(int gl) {
		return switch (gl) {
			case 10497 -> 2; case 33071 -> 0; case 33648 -> 3;
			default -> throw new IllegalArgumentException("Unsupported texture wrap mode " + gl);
		};
	}

	public long sampler() {
		if (sampler == 0) {
			int minFilter = switch (min) { case 9728, 9984, 9986 -> 0; case 9729, 9985, 9987 -> 1;
				default -> throw new IllegalArgumentException("Unsupported texture minifier " + min); };
			int mip = switch (min) { case 9984, 9985 -> 1; case 9986, 9987 -> 2; default -> 0; };
			sampler = MetalCalls.mc_sampler_new(context, address(wrapS), address(wrapT), minFilter, mag == 9729 ? 1 : 0,
				mip, 1, Math.max(0, Math.min(maxLevel, maxLod)));
			if (sampler == 0) throw new IllegalStateException("Cannot create Metal texture sampler");
		}
		return sampler;
	}

	public long handle() { return texture; }
	@Override public void close() {
		MetalCalls.mc_release(texture);
		MetalCalls.mc_release(sampler);
		texture = sampler = 0;
	}
}
