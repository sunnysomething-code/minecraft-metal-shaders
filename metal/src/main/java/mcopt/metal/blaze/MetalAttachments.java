// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import mcopt.metal.bindings.MetalCalls;
import mcopt.metal.MetalTexture;
import mcopt.metal.MetalFormat;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** One 1.20.1 framebuffer's color and optional depth attachment. All operations belong to the render thread. */
public final class MetalAttachments implements AutoCloseable {
	private static final int RGBA8_UNORM = 70;
	private static final int SAMPLED_RENDER_TARGET = MetalTexture.USAGE_RENDER_ATTACHMENT | MetalTexture.USAGE_TEXTURE_BINDING;
	private final MetalSubmission frames;
	private final long encoder;
	private final boolean useDepth;
	private final int colorFormat;
	private MetalTexture color, depth;
	private int width, height;

	public MetalAttachments(MetalSubmission frames, boolean useDepth) {
		this(frames, RGBA8_UNORM, useDepth);
	}

	public MetalAttachments(MetalSubmission frames, int colorFormat, boolean useDepth) {
		if (colorFormat != RGBA8_UNORM && colorFormat != 115 && colorFormat != 92) throw new IllegalArgumentException("Unsupported color target format " + colorFormat);
		this.colorFormat = colorFormat;
		this.frames = frames;
		this.encoder = frames.encoder();
		this.useDepth = useDepth;
	}

	public void resize(int w, int h) {
		if (w < 1 || h < 1 || w > 16384 || h > 16384) throw new IllegalArgumentException("Invalid Apple GPU framebuffer size " + w + " x " + h);
		if (w == width && h == height) return;
		var c = texture(switch (colorFormat) {
			case RGBA8_UNORM -> MetalFormat.RGBA8_UNORM; case 115 -> MetalFormat.RGBA16_FLOAT; case 92 -> MetalFormat.RG11B10_FLOAT;
			default -> throw new IllegalStateException("Unsupported framebuffer format");
		}, w, h);
		MetalTexture d = null;
		try {
			if (useDepth) d = texture(MetalFormat.D32_FLOAT, w, h);
		} catch (RuntimeException | Error failure) {
			c.close();
			throw failure;
		}
		releaseAttachments();
		color = c;
		depth = d;
		width = w;
		height = h;
	}

	private MetalTexture texture(MetalFormat format, int w, int h) {
		return MetalTexture.create(frames, "Blaze3D framebuffer", format, w, h, 1, 1, SAMPLED_RENDER_TARGET, false);
	}

	public MetalTexture colorTexture() { return color; }
	public MetalTexture depthTexture() { return depth; }
	public int colorFormat() { return colorFormat; }
	public long color() { return color == null ? 0 : color.handle(); }
	public long depth() { return depth == null ? 0 : depth.handle(); }
	public int width() { return width; }
	public int height() { return height; }

	/** mc_render_begin preserves upstream pass merging and folds compatible depth clears into an open encoder. */
	public void begin(boolean clearColor, float r, float g, float b, float a, boolean clearDepth, double glDepth) {
		if (color == null) throw new IllegalStateException("Framebuffer has no attachments");
		try (var stack = MemoryStack.stackPush()) {
			long colors = MemoryUtil.memAddress(stack.longs(color()));
			long clears = MemoryUtil.memAddress(stack.floats(clearColor ? 1f : 0f, r, g, b, a));
			mcopt.metal.Native.renderBegin(encoder, 1, colors, clears, depth(), clearDepth && useDepth ? 1 : 0,
				(float)ClipDepth.clearValue(glDepth), width, height);
		}
	}

	public void copyDepthFrom(MetalAttachments source) {
		if (source == this) return;
		if (source.frames != frames || source.depth == null || depth == null)
			throw new IllegalStateException("Depth copy requires two depth textures on the same device");
		if (width == source.width && height == source.height)
			MetalCalls.mc_blit_texture_to_texture(encoder, source.depth(), depth(), 0, 0, 0, 0, 0, width, height);
		else if (MetalCalls.mc_blaze_scale_depth(encoder, source.depth(), depth()) == 0)
			throw new IllegalStateException("Cannot encode scaled Metal depth copy");
	}

	private void releaseAttachments() {
		if (color == null) return;
		MetalCalls.mc_blaze_forget_target(encoder, color(), depth());
		if (depth != null) depth.close();
		color.close();
	}

	@Override
	public void close() {
		releaseAttachments();
		color = depth = null;
		width = height = 0;
	}
}
