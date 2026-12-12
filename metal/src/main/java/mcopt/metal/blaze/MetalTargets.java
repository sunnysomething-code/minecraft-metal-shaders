// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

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
		images.put(id, new BlazeTexture(context, uploads));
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

	public BlazeTexture currentImage() {
		var image = images.get(boundTextures[activeUnit]);
		if (image == null) throw new IllegalStateException("Texture operation needs a bound Blaze3D image");
		return image;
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
		BlazeTexture image = images.get(id);
		if (image != null) return image.sampler();
		Target target = attachmentNames.get(id);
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
	public MetalAttachments drawTarget() { return write != null ? write.attachments : defaultBuffer(); }
	public MetalAttachments readTarget() { return read != null ? read.attachments : defaultBuffer(); }

	public void viewport(int x, int y, int w, int h) {
		if (w < 0 || h < 0) throw new IllegalArgumentException("Negative viewport");
		vx = x; vy = y; vw = w; vh = h;
	}

	public void beginDraw() {
		var a = drawTarget();
		a.begin(false, 0, 0, 0, 0, false, 1);
		MetalCalls.mc_blaze_viewport(encoder, vx, vy, vw, vh);
		if (scissor) mcopt.metal.Native.scissor(encoder, sx, sy, sw, sh);
		else mcopt.metal.Native.scissor(encoder, 0, 0, a.width(), a.height());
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
		if (x == 0 && y == 0 && right == a.width() && top == a.height() && (!color || colorMask == 15)) {
			a.begin(color, cr, cg, cb, ca, depth, cd);
		} else {
			MetalCalls.mc_blaze_clear_rect(encoder, color ? a.color() : 0, depth ? a.depth() : 0, cr, cg, cb, ca,
				depth ? (float)ClipDepth.clearValue(cd) : -1f, x, y, right - x, top - y, colorMask);
		}
	}

	@Override
	public void close() {
		for (var target : framebuffers.values().toArray(Target[]::new)) target.close();
		for (var image : images.values()) image.close();
		images.clear();
		uploads.close();
		for (long sampler : attachmentSamplers) MetalCalls.mc_release(sampler);
		Arrays.fill(attachmentSamplers, 0);
		defaultBuffer.close();
		Arrays.fill(boundTextures, 0);
	}
}
