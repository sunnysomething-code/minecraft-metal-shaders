// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.compat.dh;

import com.seibel.distanthorizons.api.interfaces.render.renderDef.IDhApiBlockTextureAtlas;
import java.nio.ByteBuffer;
import mcopt.metal.bindings.MetalCalls;
import org.lwjgl.system.MemoryUtil;

/** Real storage for DH 3.4's RGBA tile upload batches. DH replays its tile registry whenever it grows the atlas. */
public final class DhAtlas implements IDhApiBlockTextureAtlas, AutoCloseable {
	private static final int STAGING_PAGE = 1 << 20;
	private final long device, encoder;
	private long texture, sampler, staging, address;
	private int width, height, used, capacity;
	private boolean batch;

	public DhAtlas(long device, long encoder) {
		if (device == 0 || encoder == 0) throw new IllegalArgumentException("Missing Metal atlas device or encoder");
		this.device = device;
		this.encoder = encoder;
	}

	/** DH limits mip filtering to the size of one 16 x 16 source tile. */
	public static int mipCount(int w, int h) {
		if (w < 1 || h < 1 || w > 16384 || h > 16384) throw new IllegalArgumentException("Invalid DH atlas size");
		return Math.min(5, Integer.SIZE - Integer.numberOfLeadingZeros(Math.max(w, h)));
	}

	@Override
	public void tryCreateOrResize(int w, int h) {
		int levels = mipCount(w, h);
		if (batch) throw new IllegalStateException("Cannot replace a DH atlas during upload");
		if (texture != 0 && width == w && height == h) return;
		// .shaderRead + private; writes are scheduled on the same Metal command queue as terrain draws.
		long next = MetalCalls.mc_texture_new(device, 70, w, h, 1, levels, 1, 0);
		if (next == 0) throw new OutOfMemoryError("Cannot allocate DH atlas " + w + " x " + h);
		if (sampler == 0) {
			// repeat, nearest min/mag, linear mip interpolation. Matches GlBlockTextureAtlas on 1.20.1.
			sampler = MetalCalls.mc_sampler_new(device, 2, 2, 0, 0, 2, 1, 4f);
			if (sampler == 0) {
				MetalCalls.mc_release(next);
				throw new IllegalStateException("Cannot allocate DH atlas sampler");
			}
		}
		MetalCalls.mc_release(texture);
		texture = next;
		width = w;
		height = h;
	}

	@Override
	public void beforeWriteToTexture() {
		if (texture == 0 || batch) throw new IllegalStateException("Invalid DH atlas upload batch");
		batch = true;
	}

	private void releasePage() {
		// Submitted copies retain the page. Later uploads always write a new page.
		MetalCalls.mcl_release(staging);
		staging = address = 0;
		capacity = used = 0;
	}

	@Override
	public void writeToTexture(ByteBuffer pixels, int x, int y, int w, int h) {
		if (!batch) throw new IllegalStateException("DH atlas batch is not open");
		if (x < 0 || y < 0 || w < 1 || h < 1 || w > width - x || h > height - y)
			throw new IllegalArgumentException("DH tile outside atlas");
		int row = w * 4;
		if (pixels.remaining() != Math.multiplyExact(row, h)) throw new IllegalArgumentException("Incorrect DH RGBA tile size");
		int pitch = (row + 255) & ~255, bytes = Math.multiplyExact(pitch, h);
		if (bytes > capacity - used) {
			releasePage();
			capacity = Math.max(STAGING_PAGE, bytes);
			staging = MetalCalls.mcl_shared_tracked_buffer(device, capacity);
			if (staging == 0) { capacity = 0; throw new OutOfMemoryError("Cannot stage DH tile uploads"); }
			address = MetalCalls.mc_buffer_contents(staging);
		}
		long dst = address + used;
		if (pixels.isDirect()) {
			long src = MemoryUtil.memAddress(pixels);
			for (int i = 0; i < h; i++) MemoryUtil.memCopy(src + (long)i * row, dst + (long)i * pitch, row);
		} else {
			for (int i = 0; i < h; i++) MemoryUtil.memByteBuffer(dst + (long)i * pitch, row)
				.put(pixels.slice(pixels.position() + i * row, row));
		}
		MetalCalls.mc_blit_buffer_to_texture(encoder, staging, used, pitch, bytes, texture, 0, 0, x, y, w, h);
		used += bytes;
	}

	@Override
	public void afterWriteToTexture() {
		if (!batch) throw new IllegalStateException("DH atlas batch is not open");
		try {
			MetalCalls.mc_blaze_generate_mipmaps(encoder, texture);
		} finally {
			releasePage();
			batch = false;
		}
	}

	public long texture() { return texture; }
	public long sampler() { return sampler; }

	@Override
	public void close() {
		releasePage();
		MetalCalls.mc_release(texture);
		MetalCalls.mc_release(sampler);
		texture = sampler = 0;
		batch = false;
	}
}
