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
	private MetalTexture color, depth, stencil;
	private boolean clearStencil;
	enum Mask { OFF, WRITE, TEST }
	private Mask mask = Mask.OFF;
	Mask mask() { return mask; }

	/** Catnip uses an independent 8-bit stencil plane for each masked UI element. */
	public void beginMask() {
		if (mask != Mask.OFF || world() || handFormat != 0 || color == null)
			throw new IllegalStateException("Invalid UI mask transition");
		if (stencil == null)
			stencil = MetalTexture.create(frames, "Blaze3D UI stencil", MetalFormat.S8_UINT,
				width, height, 1, 1, MetalTexture.USAGE_RENDER_ATTACHMENT, false);
		clearStencil = true;
		mask = Mask.WRITE;
	}

	public void testMask() {
		if (mask != Mask.WRITE) throw new IllegalStateException("Missing UI mask");
		mask = Mask.TEST;
	}

	public void endMask() { mask = Mask.OFF; clearStencil = false; }
	private int width, height;
	// Borrowed from ShadePost. Leave color() and the sampler name attached to the LDR output.
	private long worldColor;
	private int worldFormat, handFormat, worldWidth, worldHeight;
	private boolean handNeedsBindings;

	/** Hand programs use a tagged shader variant while the physical target stays RGBA8. */
	public void beginHand(int tag) {
		if (world() || handFormat != 0 || colorFormat != RGBA8_UNORM)
			throw new IllegalStateException("Invalid hand attachment transition");
		handFormat = tag;
		handNeedsBindings = true;
	}

	public void endHand() { handFormat = 0; handNeedsBindings = false; }
	public int shaderFormat() { return handFormat == 0 ? colorFormat() : handFormat; }

	public void beginWorld(long handle, int format, int liveWidth, int liveHeight) {
		if (handle == 0 || handFormat != 0 || worldColor != 0 || (format != 115 && format != 92))
			throw new IllegalStateException("Invalid HDR attachment transition");
		if (liveWidth <= 0 || liveHeight <= 0 || liveWidth > width || liveHeight > height)
			throw new IllegalArgumentException("HDR viewport exceeds its allocation");
		worldColor = handle;
		worldFormat = format;
		worldWidth = liveWidth;
		worldHeight = liveHeight;
	}

	// The TAA target stays allocated at maximum scale. Match the live area of the native terrain pass.
	public int drawWidth() { return world() ? worldWidth : width; }
	public int drawHeight() { return world() ? worldHeight : height; }

	public void endWorld() { worldColor = 0; }
	public boolean world() { return worldColor != 0; }
	private BlazeTexture borrowed;
	public long drawColor() { return world() ? worldColor : borrowed != null ? borrowed.handle() : color(); }

	/** Radar icons draw into a separately owned atlas. Never retire the atlas with this framebuffer. */
	public void attachImage(BlazeTexture image) {
		if (world() || (image != null && (image.width() != width || image.height() != height || image.channels() < 3)))
			throw new IllegalArgumentException("Mismatched external color attachment");
		if (borrowed != image) MetalCalls.mc_blaze_forget_target(encoder, drawColor(), depth());
		borrowed = image;
	}

	void generateMipmaps() {
		if (world() || borrowed != null || colorFormat != RGBA8_UNORM)
			throw new IllegalStateException("Expected an owned RGBA8 target");
		int levels = 32 - Integer.numberOfLeadingZeros(Math.max(width, height));
		if (color.getMipLevels() != levels) {
			var next = MetalTexture.create(frames, "Mipmapped framebuffer", MetalFormat.RGBA8_UNORM,
				width, height, 1, levels, SAMPLED_RENDER_TARGET, false);
			MetalCalls.mc_blit_texture_to_texture(encoder, color(), next.handle(), 0, 0, 0, 0, 0, width, height);
			MetalCalls.mc_blaze_forget_target(encoder, color(), depth());
			color.close();
			color = next;
		}
		MetalCalls.mc_blaze_generate_mipmaps(encoder, color());
	}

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
	public int colorFormat() { return world() ? worldFormat : colorFormat; }
	public long color() { return color == null ? 0 : color.handle(); }
	public long depth() { return depth == null ? 0 : depth.handle(); }
	public int width() { return width; }
	public int height() { return height; }

	/** mc_render_begin preserves upstream pass merging and folds compatible depth clears into an open encoder. */
	public void begin(boolean clearColor, float r, float g, float b, float a, boolean clearDepth, double glDepth) {
		if (color == null) throw new IllegalStateException("Framebuffer has no attachments");
		try (var stack = MemoryStack.stackPush()) {
			long colors = MemoryUtil.memAddress(stack.longs(drawColor()));
			long clears = MemoryUtil.memAddress(stack.floats(clearColor ? 1f : 0f, r, g, b, a));
			if (mask != Mask.OFF) {
				MetalCalls.mc_blaze_render_begin(encoder, 1, colors, clears, depth(), clearDepth && useDepth ? 1 : 0,
					(float)ClipDepth.clearValue(glDepth), drawWidth(), drawHeight(), stencil.handle(), clearStencil ? 1 : 0);
				clearStencil = false;
				return;
			}
			int continued = mcopt.metal.Native.renderBegin(encoder, 1, colors, clears, depth(), clearDepth && useDepth ? 1 : 0,
				(float)ClipDepth.clearValue(glDepth), drawWidth(), drawHeight());
			if (handNeedsBindings || (continued == 0 && (world() || handFormat != 0))) {
				mcopt.metal.MetalShaderRegistry.formatAdapter().bindWorld(frames.context(), encoder);
				handNeedsBindings = false;
			}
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
		endWorld();
		endHand();
		if (color == null) return;
		if (borrowed != null) attachImage(null);
		MetalCalls.mc_blaze_forget_target(encoder, color(), depth());
		endMask();
		if (stencil != null) { stencil.close(); stencil = null; }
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
