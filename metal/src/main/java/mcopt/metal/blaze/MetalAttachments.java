// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import mcopt.metal.bindings.MetalCalls;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** One 1.20.1 framebuffer's color and optional depth attachment. All operations belong to the render thread. */
public final class MetalAttachments implements AutoCloseable {
	private static final int RGBA8_UNORM = 70, DEPTH32_FLOAT = 252;
	private static final int SAMPLED_RENDER_TARGET = 1 | 4;
	private final long device, encoder;
	private final boolean useDepth;
	private final int colorFormat;
	private long color, depth;
	private int width, height;

	public MetalAttachments(long device, long encoder, boolean useDepth) {
		this(device, encoder, RGBA8_UNORM, useDepth);
	}

	public MetalAttachments(long device, long encoder, int colorFormat, boolean useDepth) {
		if (colorFormat != RGBA8_UNORM && colorFormat != 115 && colorFormat != 92) throw new IllegalArgumentException("Unsupported color target format " + colorFormat);
		this.colorFormat = colorFormat;
		if (device == 0 || encoder == 0) throw new IllegalArgumentException("Missing native Metal device or encoder");
		this.device = device;
		this.encoder = encoder;
		this.useDepth = useDepth;
	}

	public void resize(int w, int h) {
		if (w < 1 || h < 1 || w > 16384 || h > 16384) throw new IllegalArgumentException("Invalid Apple GPU framebuffer size " + w + " x " + h);
		if (w == width && h == height) return;
		long c = texture(colorFormat, w, h);
		long d = 0;
		try {
			if (useDepth) d = texture(DEPTH32_FLOAT, w, h);
		} catch (RuntimeException | Error failure) {
			MetalCalls.mc_release(c);
			throw failure;
		}
		releaseAttachments();
		color = c;
		depth = d;
		width = w;
		height = h;
	}

	private long texture(int format, int w, int h) {
		long texture = MetalCalls.mc_texture_new(device, format, w, h, 1, 1, SAMPLED_RENDER_TARGET, 0);
		if (texture == 0) throw new OutOfMemoryError("Metal framebuffer allocation failed (" + w + " x " + h + ", format " + format + ")");
		return texture;
	}

	public int colorFormat() { return colorFormat; }
	public long color() { return color; }
	public long depth() { return depth; }
	public int width() { return width; }
	public int height() { return height; }

	/** mc_render_begin preserves upstream pass merging and folds compatible depth clears into an open encoder. */
	public void begin(boolean clearColor, float r, float g, float b, float a, boolean clearDepth, double glDepth) {
		if (color == 0) throw new IllegalStateException("Framebuffer has no attachments");
		try (var stack = MemoryStack.stackPush()) {
			long colors = MemoryUtil.memAddress(stack.longs(color));
			long clears = MemoryUtil.memAddress(stack.floats(clearColor ? 1f : 0f, r, g, b, a));
			mcopt.metal.Native.renderBegin(encoder, 1, colors, clears, depth, clearDepth && useDepth ? 1 : 0,
				(float)ClipDepth.clearValue(glDepth), width, height);
		}
	}

	public void copyDepthFrom(MetalAttachments source) {
		if (source == this) return;
		if (source.device != device || source.depth == 0 || depth == 0)
			throw new IllegalStateException("Depth copy requires two depth textures on the same device");
		if (width == source.width && height == source.height)
			MetalCalls.mc_blit_texture_to_texture(encoder, source.depth, depth, 0, 0, 0, 0, 0, width, height);
		else if (MetalCalls.mc_blaze_scale_depth(encoder, source.depth, depth) == 0)
			throw new IllegalStateException("Cannot encode scaled Metal depth copy");
	}

	private void releaseAttachments() {
		if (color == 0) return;
		MetalCalls.mc_blaze_forget_target(encoder, color, depth);
		MetalCalls.mc_release(depth);
		MetalCalls.mc_release(color);
	}

	@Override
	public void close() {
		releaseAttachments();
		color = depth = 0;
		width = height = 0;
	}
}
