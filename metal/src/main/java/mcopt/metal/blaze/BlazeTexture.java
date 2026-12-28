// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import mcopt.metal.bindings.MetalCalls;

/** One named, sampled Blaze3D texture. Sampler settings survive image replacement and storage is owned by the name. */
public final class BlazeTexture implements AutoCloseable {
	private final long context;
	private final MetalSubmission frames;
	private final TextureUploads uploads;
	private long texture, spare, sampler;
	private int width, height, levels, channels, bytes, metalFormat;
	private boolean doubleBufferUploads, writable, animating, residentAtlas;
	private AtlasUpdates updates, stale;
	private AtlasAudit audit;
	private int min = 9986, mag = 9729, wrapS = 10497, wrapT = 10497, maxLevel = 1000;
	private float maxLod = 1000f;

	BlazeTexture(MetalSubmission frames, TextureUploads uploads) { this.frames = frames; this.context = frames.context(); this.uploads = uploads; }

	public void allocate(int format, int w, int h, int lastMip) {
		allocate(format, w, h, lastMip, false);
	}

	public void allocate(int format, int w, int h, int lastMip, boolean renderTarget) {
		if (w < 1 || h < 1 || w > 16384 || h > 16384 || lastMip < 0 || lastMip >= 32 - Integer.numberOfLeadingZeros(Math.max(w, h)))
			throw new IllegalArgumentException("Invalid texture size or mip count");
		int count = TexturePixels.channels(format);
		int metalFormat = switch (count) { case 1 -> 10; case 2 -> 30; default -> 70; };
		// An existing compute atlas already told us its required usage. On
		// reload upload straight into fresh writable storage, avoiding a
		// second full mip chain and copy. Never overwrite the in-flight atlas.
		boolean preferWritable = writable && updates != null && !renderTarget && count == 4;
		long next = preferWritable ? MetalCalls.mc_texture_new(context, metalFormat, w, h, 1, lastMip + 1, 3, 0) : 0;
		boolean allocatedWritable = next != 0;
		if (!allocatedWritable) next = newStorage(metalFormat, w, h, lastMip + 1, renderTarget);
		releaseUpdates();
		writable = allocatedWritable;
		MetalCalls.mc_release(texture);
		MetalCalls.mc_release(spare);
		spare = 0;
		texture = next;
		this.metalFormat = metalFormat;
		width = w; height = h; levels = lastMip + 1; channels = count; bytes = count == 3 ? 4 : count;
		parameter(33085, lastMip);
		parameter(33083, lastMip);
	}

	private long newStorage(int format, int w, int h, int levels, boolean renderTarget) {
		long handle = MetalCalls.mc_texture_new(context, format, w, h, 1, levels, renderTarget ? 5 : 1, 0);
		if (handle == 0) throw new OutOfMemoryError("Metal texture allocation failed for " + w + " x " + h);
		return handle;
	}

	/** Called after the initial upload so the spare starts with the same static sprites. */
	public void animated(long encoder, boolean compute, boolean alternating, boolean resident) {
		if (channels != 4 || texture == 0 || updates != null) return;
		if (compute && !writable) {
			long next = MetalCalls.mc_texture_new(context, metalFormat, width, height, 1, levels, 3, 0);
			if (next != 0) {
				copyAtlas(encoder, next);
				MetalCalls.mc_release(texture);
				texture = next;
				writable = true;
			}
		}
		// The previous pack's usage hint cannot select a different update path.
		writable &= compute;
		residentAtlas = resident;
		updates = new AtlasUpdates(context, resident);
		if (AtlasAudit.ENABLED) audit = new AtlasAudit(this, frames, levels);
		if (alternating) {
			spare = MetalCalls.mc_texture_new(context, metalFormat, width, height, 1, levels, writable ? 3 : 1, 0);
			if (spare != 0) {
				copyAtlas(encoder, spare);
				stale = new AtlasUpdates(context, resident);
			}
		}
		if (resident) {
			MetalCalls.mc_texture_resident(context, texture, 1);
			if (spare != 0) MetalCalls.mc_texture_resident(context, spare, 1);
		}
	}

	private void copyAtlas(long encoder, long dst) {
		for (int i = 0; i < levels; i++) MetalCalls.mc_blit_texture_to_texture(encoder, texture, dst, i,
			0, 0, 0, 0, Math.max(1, width >> i), Math.max(1, height >> i));
	}

	public static boolean auditAnimations() { return AtlasAudit.ENABLED; }

	public void beginAnimation() {
		animating = updates != null;
		if (audit != null) audit.begin();
	}

	public void endAnimation(long encoder, long own) {
		if (!animating) return;
		animating = false;
		if (updates.empty()) {
			if (audit != null) audit.end();
			return;
		}
		updates.flush(uploads);
		long pipeline = writable ? own : 0;
		if (stale == null) {
			updates.copy(pipeline, encoder, texture, levels);
		} else {
			// Replay last tick's pixels from scratch without reading the atlas in flight.
			stale.copy(pipeline, encoder, spare, levels);
			updates.copy(pipeline, encoder, spare, levels);
			long previous = texture;
			texture = spare;
			spare = previous;
			AtlasUpdates old = stale;
			stale = updates;
			updates = old;
		}
		updates.reset();
		if (audit != null) audit.end();
	}

	private void releaseUpdates() {
		if (residentAtlas) {
			MetalCalls.mc_texture_resident(context, texture, 0);
			if (spare != 0) MetalCalls.mc_texture_resident(context, spare, 0);
		}
		if (updates != null) updates.close();
		if (stale != null) stale.close();
		updates = stale = null;
		audit = null;
		residentAtlas = animating = false;
	}

	void doubleBufferUploads() { doubleBufferUploads = true; }

	private void check(int level, int x, int y, int w, int h) {
		if (texture == 0 || level < 0 || level >= levels || x < 0 || y < 0 || w < 0 || h < 0 ||
			w > Math.max(1, width >> level) - x || h > Math.max(1, height >> level) - y)
			throw new IllegalArgumentException("Image rectangle outside allocated Metal mip");
	}

	public void upload(int level, int x, int y, int w, int h, int format, int type, long source, TexturePixels unpack) {
		check(level, x, y, w, h);
		if (type != 0x1401 || source == 0) throw new IllegalArgumentException("Expected unsigned-byte texture data");
		int n = TexturePixels.channels(format);
		if (animating) {
			if (audit != null) audit.write(level, x, y, w, h, source + unpack.start(w, n), unpack.pitch(w, n), n);
			updates.add(level, x, y, w, h, source + unpack.start(w, n), unpack.pitch(w, n), n);
			return;
		}
		boolean swap = doubleBufferUploads && levels == 1 && x == 0 && y == 0 && w == width && h == height;
		if (swap && spare == 0) spare = newStorage(metalFormat, width, height, levels, false);
		uploads.upload(swap ? spare : texture, level, x, y, w, h, source + unpack.start(w, n), unpack.pitch(w, n), n, bytes, channels);
		if (stale != null) {
			// External resource-pack writes can overlap old animation rectangles.
			stale.copy(0, uploads.encoder(), spare, levels);
			stale.reset();
			uploads.upload(spare, level, x, y, w, h, source + unpack.start(w, n), unpack.pitch(w, n), n, bytes, channels);
		}
		if (swap) {
			long previous = texture;
			texture = spare;
			spare = previous;
		}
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
			case 33082, 33084, 34049 -> {
				if (value != 0) throw new IllegalArgumentException("Unsupported nonzero texture base level, minimum LOD or bias");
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

	public float[] samplerParams() {
		return new float[]{address(wrapS), address(wrapT), minFilter(), mag == 9729 ? 1 : 0, mipFilter(), 1, Math.max(0, Math.min(maxLevel, maxLod))};
	}

	private int minFilter() {
		return switch (min) { case 9728, 9984, 9986 -> 0; case 9729, 9985, 9987 -> 1;
				default -> throw new IllegalArgumentException("Unsupported texture minifier " + min); };
	}

	private int mipFilter() {
		return switch (min) { case 9984, 9985 -> 1; case 9986, 9987 -> 2; default -> 0; };
	}

	public long sampler() {
		if (sampler == 0) {
			sampler = MetalCalls.mc_sampler_new(context, address(wrapS), address(wrapT), minFilter(), mag == 9729 ? 1 : 0,
				mipFilter(), 1, Math.max(0, Math.min(maxLevel, maxLod)));
			if (sampler == 0) throw new IllegalStateException("Cannot create Metal texture sampler");
		}
		return sampler;
	}

	public int channels() { return channels; }
	public int levels() { return levels; }
	public int width() { return width; }
	public int height() { return height; }
	public long handle() { return texture; }
	@Override public void close() {
		releaseUpdates();
		MetalCalls.mc_release(texture);
		MetalCalls.mc_release(spare);
		MetalCalls.mc_release(sampler);
		texture = spare = sampler = 0;
	}
}
