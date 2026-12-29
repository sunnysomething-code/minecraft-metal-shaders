// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import mcopt.metal.bindings.MetalCalls;
import org.lwjgl.system.MemoryUtil;

/** Sequential sub-allocations in shared, tracked MTLBuffers. Encoded blits retain each page through GPU completion. */
public final class TextureUploads implements AutoCloseable {
	private static final int PAGE_BYTES = 1 << 20;
	private static final int ATLAS_BATCH_BYTES = 16 * PAGE_BYTES;
	private final long device, encoder;
	private MetalSubmission atlas;
	private long batchBytes;
	private long page, base;
	private int used, capacity;

	public TextureUploads(long device, long encoder) { this.device = device; this.encoder = encoder; }

	long encoder() { return encoder; }

	// Only TextureAtlas.upload runs at this resource-loading boundary. Do not
	// split normal render passes, per-tick animation or framebuffer transfers.
	void loadAtlas(MetalSubmission frames, Runnable load) {
		if (atlas != null) {
			load.run();
			return;
		}
		atlas = frames;
		try {
			load.run();
		} finally {
			atlas = null;
			batchBytes = 0;
		}
	}

	public void upload(long texture, int level, int x, int y, int w, int h, long source, long srcPitch,
			int srcComponents, int destBytes, int destChannels) {
		if (w == 0 || h == 0) return;
		if (source == 0 || texture == 0) throw new IllegalArgumentException("Missing texture upload storage");
		// Buffer-to-texture blits require whole destination pixels, unlike
		// buffer-backed linear textures. Align each start for mixed R8/RG8/RGBA8
		// pages, keeping even the smallest sprite mip rows tightly packed.
		int pitch = Math.multiplyExact(w, destBytes), bytes = Math.multiplyExact(pitch, h);
		used = (used + 3) & ~3;
		if (bytes > capacity - used) {
			close();
			int size = Math.max(PAGE_BYTES, bytes);
			// Encoded blits retain even closed pages. Split only at page
			// boundaries and leave the tail ordered with subsequent draws.
			if (atlas != null && batchBytes != 0 && batchBytes + size > ATLAS_BATCH_BYTES) {
				atlas.submitAtlasBatch();
				batchBytes = 0;
			}
			long next = MetalCalls.mcl_shared_tracked_buffer(device, size);
			if (next == 0) throw new OutOfMemoryError("Cannot allocate Metal texture staging buffer");
			if (atlas != null) batchBytes += size;
			page = next;
			base = MetalCalls.mc_buffer_contents(next);
			capacity = size;
		}
		if (srcPitch == pitch && srcComponents == destBytes && srcComponents == destChannels) {
			MemoryUtil.memCopy(source, base + used, bytes);
		} else {
			for (int i = 0; i < h; i++)
				TexturePixels.copy(source + srcPitch * i, base + used + (long)pitch * i, w, srcComponents, srcComponents, destBytes, destChannels);
		}
		MetalCalls.mc_blit_buffer_to_texture(encoder, page, used, pitch, 0, texture, 0, level, x, y, w, h);
		used += bytes;
	}

	@Override
	public void close() {
		if (page != 0) MetalCalls.mcl_release(page);
		page = base = 0;
		used = capacity = 0;
	}
}
