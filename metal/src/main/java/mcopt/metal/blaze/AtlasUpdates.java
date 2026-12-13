// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import mcopt.metal.bindings.MetalCalls;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryUtil;

/** 1.20.1 tickers upload already interpolated sprite pixels. Pack their rectangles into
 * resident scratch textures. A page costs one native mip-copy encoder regardless of sprite count. */
final class AtlasUpdates implements AutoCloseable {
	private final long context;
	private final boolean resident;
	private final ArrayList<Page> pages = new ArrayList<>();
	private int used;

	AtlasUpdates(long context, boolean resident) {
		this.context = context;
		this.resident = resident;
	}

	private final class Page {
		final long texture;
		final int width, height;
		final ByteBuffer pixels;
		int x, y, right, bottom, count;
		IntBuffer records = BufferUtils.createIntBuffer(7 * 128);
		IntBuffer grouped = BufferUtils.createIntBuffer(7 * 128);

		Page(int w, int h) {
			width = Math.max(512, w);
			height = Math.max(256, h);
			pixels = BufferUtils.createByteBuffer(Math.multiplyExact(Math.multiplyExact(width, height), 4));
			texture = MetalCalls.mc_texture_new(context, 70, width, height, 1, 1, 1, 0);
			if (texture == 0) throw new OutOfMemoryError("Metal animation scratch");
			if (resident) MetalCalls.mc_texture_resident(context, texture, 1);
		}

		void close() {
			if (resident) MetalCalls.mc_texture_resident(context, texture, 0);
			MetalCalls.mc_release(texture);
		}

		boolean fit(int w, int h) {
			if (x + w > width) { x = 0; y = bottom; }
			return w <= width && y + h <= height;
		}

		void record(int mip, int dx, int dy, int w, int h) {
			if (records.remaining() < 7) {
				var larger = BufferUtils.createIntBuffer(records.capacity() * 2);
				larger.put(records.flip());
				records = larger;
				grouped = BufferUtils.createIntBuffer(records.capacity());
			}
			records.put(x).put(y).put(dx).put(dy).put(w).put(h).put(mip);
			count++;
			x += w;
			right = Math.max(right, x);
			bottom = Math.max(bottom, y + h);
		}

		void copy(long own, long encoder, long destination, int levels) {
			grouped.clear();
			for (int level = 0; level < levels; level++) {
				for (int i = 0; i < count * 7; i += 7) {
					if (records.get(i + 6) == level) for (int k = 0; k < 7; k++) grouped.put(records.get(i + k));
				}
			}
			long rects = MemoryUtil.memAddress(grouped.flip());
			if (own != 0 && MetalCalls.mco_anim_copy_mips(own, encoder, texture, destination, rects, count) != 0) return;
			if (MetalCalls.mco_anim_blit_mips(0, encoder, texture, destination, rects, count) == 0)
				throw new IllegalStateException("Cannot copy animated atlas mips");
		}
	}

	void add(int mip, int dx, int dy, int w, int h, long pixels, long pitch, int channels) {
		if (w == 0 || h == 0) return;
		if (pixels == 0) throw new IllegalArgumentException("Missing sprite pixels");
		Page page = used == 0 ? null : pages.get(used - 1);
		if (page == null || !page.fit(w, h)) {
			if (used == pages.size()) pages.add(new Page(w, h));
			page = pages.get(used);
			if (!page.fit(w, h)) {
				Page bigger = new Page(Math.max(page.width, w), Math.max(page.height, h));
				page.close();
				pages.set(used, page = bigger);
			}
			used++;
		}
		// Copy now. The ticker may overwrite or close its NativeImage before the batch ends.
		long dst = MemoryUtil.memAddress(page.pixels) + (page.y * (long)page.width + page.x) * 4;
		for (int row = 0; row < h; row++)
			TexturePixels.copy(pixels + pitch * row, dst + 4L * page.width * row, w, channels, channels, 4, 4);
		page.record(mip, dx, dy, w, h);
	}

	// Encode one tracked upload per scratch page. Only the recorded rectangles reach
	// the atlas. Alternating storage replays the previous GPU texture without uploading it again.
	void flush(TextureUploads uploads) {
		for (int i = 0; i < used; i++) {
			Page page = pages.get(i);
			uploads.upload(page.texture, 0, 0, 0, page.right, page.bottom,
				MemoryUtil.memAddress(page.pixels), 4L * page.width, 4, 4, 4);
		}
	}

	boolean empty() { return used == 0; }

	void copy(long own, long encoder, long destination, int levels) {
		for (int i = 0; i < used; i++) pages.get(i).copy(own, encoder, destination, levels);
	}

	void reset() {
		for (int i = 0; i < used; i++) {
			Page page = pages.get(i);
			page.records.clear();
			page.x = page.y = page.right = page.bottom = page.count = 0;
		}
		used = 0;
	}

	@Override public void close() {
		for (Page page : pages) page.close();
		pages.clear();
		used = 0;
	}
}
