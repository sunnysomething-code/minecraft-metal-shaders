// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import org.lwjgl.system.MemoryUtil;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import mcopt.metal.bindings.MetalCalls;

/** 1.20.1 exposes integer framebuffer and sampler names to game code. Resolve those names only within this context. */
public final class MetalTargets implements AutoCloseable {
	private final MetalSubmission frames;
	private final long context, encoder;
	private final Map<Integer, Target> framebuffers = new HashMap<>();
	private final Map<Integer, BlazeTexture> images = new HashMap<>();
	private final TextureUploads uploads;
	public final TexturePixels pack = new TexturePixels(), unpack = new TexturePixels();
	private final Map<Integer, Long> textures = new HashMap<>();
	private final int[] boundTextures = new int[12]; // GlStateManager.TEXTURE_COUNT
	private int nextName = 1, activeUnit;
	private final MetalAttachments defaultBuffer;
	private final Map<Integer, Target> attachmentNames = new HashMap<>();
	private final long[] attachmentSamplers = new long[2];
	public BlazeSky sky;
	public boolean precipitation;
	final org.joml.Matrix4f skyProjection = new org.joml.Matrix4f();
	public float discRadius;
	public final BlazeRasterState raster = new BlazeRasterState();
	private int defaultWidth, defaultHeight;
	private Target write, read;
	private int vx, vy, vw, vh, sx, sy, sw, sh;
	private boolean scissor, depthWrite = true;
	private int colorMask = 15;
	private float cr, cg, cb, ca;
	private double cd = 1;

	public MetalTargets(MetalSubmission frames) {
		this.frames = frames;
		this.context = frames.context();
		this.encoder = frames.encoder();
		uploads = new TextureUploads(context, encoder);
		defaultBuffer = new MetalAttachments(frames, true);
	}

	public void configureDefault(int width, int height) {
		if (width < 1 || height < 1) return;
		if (defaultWidth == 0) viewport(0, 0, width, height);
		defaultWidth = width;
		defaultHeight = height;
	}

	private MetalAttachments defaultBuffer() {
		defaultBuffer.resize(defaultWidth, defaultHeight);
		return defaultBuffer;
	}

	private int name() {
		int result = nextName;
		nextName = Math.incrementExact(nextName);
		return result;
	}

	public final class Target implements AutoCloseable {
		public final MetalAttachments attachments;
		public final int framebuffer, color, depth;
		public int filter = 0x2600;
		private BlazeTexture samplerState;

		/** Optional per-attachment sampler parameters for modded targets with mip chains. */
		public void parameter(int name, float value) {
			if (samplerState == null) {
				samplerState = new BlazeTexture(frames, uploads);
				samplerState.parameter(10241, filter);
				samplerState.parameter(10240, filter);
				samplerState.parameter(10242, 33071);
				samplerState.parameter(10243, 33071);
			}
			samplerState.parameter(name, value);
		}

		private Target(boolean useDepth, int w, int h) {
			framebuffer = name();
			color = name();
			depth = useDepth ? name() : -1;
			attachments = new MetalAttachments(frames, useDepth);
			attachments.resize(w, h);
			framebuffers.put(framebuffer, this);
			textures.put(color, attachments.color());
			attachmentNames.put(color, this);
			if (useDepth) attachmentNames.put(depth, this);
			if (useDepth) textures.put(depth, attachments.depth());
		}

		@Override
		public void close() {
			if (framebuffers.remove(framebuffer) == null) return;
			if (samplerState != null) samplerState.close();
			attachmentNames.remove(color);
			attachmentNames.remove(depth);
			textures.remove(color);
			textures.remove(depth);
			for (int i = 0; i < boundTextures.length; i++)
				if (boundTextures[i] == color || boundTextures[i] == depth) boundTextures[i] = 0;
			if (write == this) write = null;
			if (read == this) read = null;
			attachments.close();
		}
	}

	public Target create(boolean depth, int w, int h) { return new Target(depth, w, h); }

	public void bind(int mode, int id) {
		Target target = id == 0 ? null : framebuffers.get(id);
		if (id != 0 && target == null) throw new IllegalArgumentException("Unknown Metal framebuffer " + id);
		switch (mode) {
			case 0x8D40 -> { write = target; read = target; }
			case 0x8CA8 -> read = target;
			case 0x8CA9 -> write = target;
			default -> throw new IllegalArgumentException("Unknown framebuffer binding " + mode);
		}
	}

	/** RenderSystem sampler integers and RenderTarget.bindRead share this lookup. Zero unbinds the texture. */
	public long texture(int id) {
		if (id == 0) return 0;
		BlazeTexture image = images.get(id);
		if (image != null) return image.handle();
		Long value = textures.get(id);
		if (value == null) throw new IllegalArgumentException("Unknown Metal attachment texture " + id);
		return value;
	}

	public int newImage() {
		int id = name();
		images.put(id, new BlazeTexture(frames, uploads));
		return id;
	}

	public void deleteImage(int id) {
		var image = images.remove(id);
		if (image == null) return;
		for (int i = 0; i < boundTextures.length; i++) if (boundTextures[i] == id) boundTextures[i] = 0;
		image.close();
	}

	public BlazeTexture image(int id) {
		BlazeTexture image = images.get(id);
		if (image == null) throw new IllegalStateException("Missing Blaze3D texture " + id);
		return image;
	}

	public void generateBoundMipmaps() {
		var target = boundAttachment();
		if (target == null) {
			var image = currentImage();
			if (image.levels() > 1) MetalCalls.mc_blaze_generate_mipmaps(encoder, image.handle());
			return;
		}
		if (target.color != boundTextures[activeUnit]) throw new IllegalArgumentException("Cannot mipmap depth");
		target.attachments.generateMipmaps();
		textures.put(target.color, target.attachments.color());
	}

	// GL texture zero has sampler parameters, but no allocated image. Xaero resets LOD
	// before its deferred tile binder runs. Never apply this state to the next named tile.
	private BlazeTexture defaultSampler;
	public void boundParameter(int key, float value) {
		if (boundTextures[activeUnit] == 0) {
			if (defaultSampler == null) defaultSampler = new BlazeTexture(frames, uploads);
			defaultSampler.parameter(key, value);
			return;
		}
		Target a = boundAttachment();
		if (a != null) a.parameter(key, value);
		else currentImage().parameter(key, value);
	}

	public Target boundAttachment() { return attachmentNames.get(boundTextures[activeUnit]); }
	public MetalAttachments boundColorAttachment() {
		var target = boundAttachment();
		if (target == null || target.color != boundTextures[activeUnit])
			throw new IllegalStateException("Expected a bound framebuffer color texture");
		return target.attachments;
	}

	public BlazeTexture currentImage() {
		var image = images.get(boundTextures[activeUnit]);
		if (image == null) throw new IllegalStateException("Texture operation needs a bound Blaze3D image");
		return image;
	}

	/** Screenshot.downloadTexture binds the framebuffer's color name, not a regular image. */
	public void readTexture(int level, int format, int type, long destination) {
		int id = boundTextures[activeUnit];
		var target = attachmentNames.get(id);
		if (target == null) {
			currentImage().read(encoder, frames::drain, level, destination, format, type, pack);
			return;
		}
		if (level != 0 || (target.depth == id) != (format == 0x1902))
			throw new IllegalArgumentException("Mismatched framebuffer read");
		var a = target.attachments;
		readPixels(a, 0, 0, a.width(), a.height(), format, type, destination, Long.MAX_VALUE);
	}

	public void readPixels(MetalAttachments a, int x, int y, int w, int h, int format, int type, long dst, long available) {
		readPixels(a, x, y, w, h, format, type, dst, available, false);
	}

	/** GL framebuffer captures count rows from the bottom. Texture downloads keep storage order. */
	public void readPixels(MetalAttachments a, int x, int y, int w, int h, int format, int type, long dst, long available, boolean bottomUp) {
		if (w == 0 || h == 0) return;
		boolean floatDepth = format == 0x1902 && type == 0x1406;
		boolean floatRgb = format == 0x1907 && type == 0x1406;
		boolean packedBgra = format == 0x80E1 && type == 0x8367;
		if ((!floatDepth && !floatRgb && !packedBgra && type != 0x1401) || dst == 0 || x < 0 || y < 0 || w < 0 || h < 0 || x > a.width() - w || y > a.height() - h)
			throw new IllegalArgumentException("Invalid framebuffer read");
		boolean depth = format == 0x1902, bgr = format == 0x80E0;
		int bytes = floatRgb ? 12 : floatDepth || packedBgra ? 4 : depth ? 1 : bgr ? 3 : TexturePixels.channels(format);
		long start = pack.start(w, bytes), stride = pack.pitch(w, bytes);
		if (Math.addExact(Math.addExact(start, Math.multiplyExact(h - 1L, stride)), (long)w * bytes) > available)
			throw new IllegalArgumentException("Insufficient pixel pack storage");
		long source = depth ? a.depth() : a.color();
		if (source == 0) throw new IllegalStateException("Missing framebuffer attachment");
		int pitch = (w * 4 + 255) & ~255;
		long buffer = MetalCalls.mcl_shared_tracked_buffer(context, (long)pitch * h);
		if (buffer == 0) throw new OutOfMemoryError("Metal framebuffer readback");
		try {
			MetalCalls.mc_blit_texture_to_buffer(encoder, source, 0, x, bottomUp ? a.height() - y - h : y, w, h, buffer, 0, pitch);
			frames.drain();
			long row = MetalCalls.mc_buffer_contents(buffer);
			for (int i = 0; i < h; i++, row += pitch) {
				long out = dst + start + (bottomUp ? h - 1 - i : i) * stride;
				if (floatDepth) {
					for (int j = 0; j < w; j++)
						MemoryUtil.memPutFloat(out + j * 4L, 1f - MemoryUtil.memGetFloat(row + j * 4L));
				} else if (depth) {
					for (int j = 0; j < w; j++)
						MemoryUtil.memPutByte(out + j, (byte)Math.round(255 * (1f - MemoryUtil.memGetFloat(row + j * 4L))));
				} else if (floatRgb) {
					// CPM reads normalized RGB floats.
					for (int j = 0; j < w; j++) for (int k = 0; k < 3; k++)
						MemoryUtil.memPutFloat(out + j * 12L + k * 4L, (MemoryUtil.memGetByte(row + j * 4L + k) & 255) / 255f);
				} else if (packedBgra) {
					// BGRA + UNSIGNED_INT_8_8_8_8_REV gives a Java ARGB integer.
					for (int j = 0; j < w; j++) {
						int c = MemoryUtil.memGetInt(row + j * 4L);
						MemoryUtil.memPutInt(out + j * 4L, (c & 0xff00ff00) | ((c & 255) << 16) | ((c >>> 16) & 255));
					}
				} else if (bgr) {
					for (int j = 0; j < w; j++) for (int k = 0; k < 3; k++)
						MemoryUtil.memPutByte(out + j * 3L + k, MemoryUtil.memGetByte(row + j * 4L + 2 - k));
				} else TexturePixels.copy(row, out, w, 4, 4, bytes, bytes);
			}
		} finally { MetalCalls.mcl_release(buffer); }
	}

	public void doubleBufferUploads(int id) {
		var image = images.get(id);
		if (image != null) image.doubleBufferUploads();
	}

	public void pixelStore(int parameter, int value) {
		switch (parameter) {
			case 3314 -> unpack.rowLength(value); case 3315 -> unpack.skipRows(value);
			case 3316 -> unpack.skipPixels(value); case 3317 -> unpack.alignment(value);
			case 3330 -> pack.rowLength(value); case 3331 -> pack.skipRows(value);
			case 3332 -> pack.skipPixels(value); case 3333 -> pack.alignment(value);
			default -> throw new IllegalArgumentException("Unsupported pixel storage parameter " + parameter);
		}
	}

	public void loadAtlas(Runnable load) { uploads.loadAtlas(frames, load); }
	public void endUploads() { uploads.close(); }

	public void activeTexture(int unit) {
		if (unit < 0 || unit >= boundTextures.length) throw new IllegalArgumentException("Invalid Blaze3D texture unit " + unit);
		activeUnit = unit;
	}
	public void bindTexture(int id) { bindTexture(activeUnit, id); }

	public void bindTexture(int unit, int id) {
		if (id != 0 && !images.containsKey(id) && !textures.containsKey(id))
			throw new IllegalArgumentException("Unknown Metal texture name " + id);
		boundTextures[unit] = id;
	}

	public int colorMask() { return colorMask; }
	public boolean depthWrite() { return depthWrite; }
	public long sampledSampler(int unit) {
		int id = boundTextures[unit];
		if (id == 0 && defaultSampler != null) return defaultSampler.sampler();
		BlazeTexture image = images.get(id);
		if (image != null) return image.sampler();
		Target target = attachmentNames.get(id);
		if (target != null && target.color == id && target.samplerState != null) return target.samplerState.sampler();
		int linear = target != null && target.color == id && target.filter == 0x2601 ? 1 : 0;
		if (attachmentSamplers[linear] == 0) {
			attachmentSamplers[linear] = MetalCalls.mc_sampler_new(context, 0, 0, linear, linear, 0, 1, 0);
			if (attachmentSamplers[linear] == 0) throw new OutOfMemoryError("Metal framebuffer sampler");
		}
		return attachmentSamplers[linear];
	}

	public long sampledTexture(int unit) { return texture(boundTextures[unit]); }
	public MetalAttachments attachments(int framebuffer) {
		if (framebuffer == 0) return defaultBuffer();
		var target = framebuffers.get(framebuffer);
		if (target == null) throw new IllegalArgumentException("Unknown Metal framebuffer " + framebuffer);
		return target.attachments;
	}
	public int drawFramebuffer() { return write == null ? 0 : write.framebuffer; }
	public int readFramebuffer() { return read == null ? 0 : read.framebuffer; }
	public MetalAttachments drawTarget() { return write != null ? write.attachments : defaultBuffer(); }
	public MetalAttachments readTarget() { return read != null ? read.attachments : defaultBuffer(); }

	/** Catnip copies the window into a second framebuffer and then draws its UI there.
	 * At 1:1 scale nearest and linear filtering both sample exact texel centres. */
	public void blitFramebuffer(int x0, int y0, int x1, int y1, int u0, int v0, int u1, int v1, int mask, int filter) {
		var src = readTarget();
		var dst = drawTarget();
		if (mask == 0x100 && filter == 0x2600 && !scissor && x0 == 0 && y0 == 0 && u0 == 0 && v0 == 0
				&& x1 == src.width() && y1 == src.height() && u1 == dst.width() && v1 == dst.height()) {
			dst.copyDepthFrom(src);
			return;
		}
		if (mask != 0x4000 || (filter != 0x2600 && filter != 0x2601) || src.colorFormat() != dst.colorFormat()
				|| x0 < 0 || y0 < 0 || u0 < 0 || v0 < 0 || x1 > src.drawWidth() || y1 > src.drawHeight()
				|| u1 > dst.drawWidth() || v1 > dst.drawHeight() || x1 < x0 || y1 < y0
				|| x1 - x0 != u1 - u0 || y1 - y0 != v1 - v0 || src.drawColor() == dst.drawColor())
			throw new UnsupportedOperationException("Metal framebuffer blit " + readFramebuffer() + " -> " + drawFramebuffer()
				+ ", mask=" + mask + ", filter=" + filter + ", " + (x1-x0) + "x" + (y1-y0) + " -> " + (u1-u0) + "x" + (v1-v0));
		int left = scissor ? Math.max(u0, sx) : u0;
		int bottom = scissor ? Math.max(v0, sy) : v0;
		int right = scissor ? (int)Math.min(u1, (long)sx + sw) : u1;
		int top = scissor ? (int)Math.min(v1, (long)sy + sh) : v1;
		if (left >= right || bottom >= top) return;
		MetalCalls.mc_blit_texture_to_texture(encoder, src.drawColor(), dst.drawColor(), 0,
			left, dst.drawHeight() - top, x0 + left - u0, src.drawHeight() - (y0 + top - v0), right - left, top - bottom);
	}

	public void viewport(int x, int y, int w, int h) {
		if (w < 0 || h < 0) throw new IllegalArgumentException("Negative viewport");
		vx = x; vy = y; vw = w; vh = h;
	}

	public void beginDraw() {
		var a = drawTarget();
		a.begin(false, 0, 0, 0, 0, false, 1);
		if (a.world() && (a.drawWidth() != a.width() || a.drawHeight() != a.height())) {
			double dx = (double)a.drawWidth() / a.width(), dy = (double)a.drawHeight() / a.height();
			int x = (int)Math.round(vx * dx), y = (int)Math.round(vy * dy);
			MetalCalls.mc_blaze_viewport(encoder, x, y, (int)Math.round((vx + (long)vw) * dx) - x, (int)Math.round((vy + (long)vh) * dy) - y);
			if (scissor) {
				x = (int)Math.round(sx * dx);
				y = (int)Math.round(sy * dy);
				mcopt.metal.Native.scissor(encoder, x, y, (int)Math.round((sx + (long)sw) * dx) - x, (int)Math.round((sy + (long)sh) * dy) - y);
			} else mcopt.metal.Native.scissor(encoder, 0, 0, a.drawWidth(), a.drawHeight());
			return;
		}
		MetalCalls.mc_blaze_viewport(encoder, vx, vy, vw, vh);
		if (scissor) mcopt.metal.Native.scissor(encoder, sx, sy, sw, sh);
		else mcopt.metal.Native.scissor(encoder, 0, 0, a.width(), a.height());
	}

	public boolean scissorEnabled() { return scissor; }
	public void readBox(boolean clip, int[] box) {
		box[0] = clip ? sx : vx;
		box[1] = clip ? sy : vy;
		box[2] = clip ? sw : vw;
		box[3] = clip ? sh : vh;
	}

	public void scissor(boolean on) { scissor = on; }
	public void scissorBox(int x, int y, int w, int h) {
		if (w < 0 || h < 0) throw new IllegalArgumentException("Negative scissor size");
		sx = x; sy = y; sw = w; sh = h;
	}
	public void colorMask(boolean r, boolean g, boolean b, boolean a) {
		colorMask = (r ? 8 : 0) | (g ? 4 : 0) | (b ? 2 : 0) | (a ? 1 : 0);
	}
	public void depthMask(boolean on) { depthWrite = on; }
	public void clearColor(float r, float g, float b, float a) { cr = r; cg = g; cb = b; ca = a; }
	public void clearDepth(double gl) { cd = gl; }

	public void clear(int mask) {
		var a = drawTarget();
		boolean color = (mask & 0x4000) != 0 && colorMask != 0;
		boolean depth = (mask & 0x0100) != 0 && depthWrite && a.depth() != 0;
		if (!color && !depth) return; // RGBA8 + Depth32Float has no stencil bits.
		int x = scissor ? Math.max(0, sx) : 0, y = scissor ? Math.max(0, sy) : 0;
		int right = scissor ? (int)Math.min(a.width(), (long)sx + sw) : a.width();
		int top = scissor ? (int)Math.min(a.height(), (long)sy + sh) : a.height();
		if (right <= x || top <= y) return;
		float r = cr, g = cg, b = cb;
		if (color && a.world()) {
			var hdr = mcopt.metal.MetalShaderRegistry.formatAdapter().worldClear(r, g, b);
			r = hdr[0]; g = hdr[1]; b = hdr[2];
		}
		if (x == 0 && y == 0 && right == a.width() && top == a.height() && (!color || colorMask == 15)) {
			a.begin(color, r, g, b, ca, depth, cd);
		} else {
			MetalCalls.mc_blaze_clear_rect(encoder, color ? a.drawColor() : 0, depth ? a.depth() : 0, r, g, b, ca,
				depth ? (float)ClipDepth.clearValue(cd) : -1f, x, y, right - x, top - y, colorMask);
		}
	}

	@Override
	public void close() {
		for (var target : framebuffers.values().toArray(Target[]::new)) target.close();
		for (var image : images.values()) image.close();
		images.clear();
		if (defaultSampler != null) defaultSampler.close();
		defaultSampler = null;
		uploads.close();
		for (long sampler : attachmentSamplers) MetalCalls.mc_release(sampler);
		Arrays.fill(attachmentSamplers, 0);
		defaultBuffer.close();
		Arrays.fill(boundTextures, 0);
	}
}
