package mcopt.metal;

import org.joml.Vector4fc;
import org.jspecify.annotations.Nullable;

public final class MetalTexture implements AutoCloseable {
	public static final int USAGE_COPY_DST = 1, USAGE_COPY_SRC = 2, USAGE_TEXTURE_BINDING = 4,
		USAGE_RENDER_ATTACHMENT = 8, USAGE_CUBEMAP_COMPATIBLE = 16;
	private static long residentBytesTotal, residentCount;
	private final int usage, width, height, layers, mips;
	private final String label;
	private final MetalFormat format;
	final long handle;
	/** The encoder log: the submit this texture was last bound in (cold binds: not in the last 30). */
	long encLastBind = -1000;
	/** -Dmcopt.metal.residentAnim: in the animation frames' residency set (removed before release), and its bytes. */
	boolean resident;
	long residentBytes;
	/** Created with ShaderWrite usage (a compute kernel may write it). */
	boolean shaderWrite;
	private final MetalResourceOwner encoder;
	private boolean closed;

	/**
	 * A clear that hasn't touched memory yet. Tile GPUs pay a full framebuffer write for a standalone clear and another
	 * read when the next pass loads it; folding the clear into the next pass's load action costs nothing.
	 */
	@Nullable Vector4fc pendingColorClear;
	double pendingDepthClear = Double.NaN;

	MetalTexture(MetalResourceOwner encoder, long handle, int usage, String label, MetalFormat format, int width, int height, int layers, int mips) {
		if (handle == 0) throw new OutOfMemoryError("Metal texture " + label);
		this.usage = usage; this.label = label; this.format = format;
		this.width = width; this.height = height; this.layers = layers; this.mips = mips;
		this.encoder = encoder;
		this.handle = handle;
	}

	public static MetalTexture create(MetalResourceOwner owner, String label, MetalFormat format, int width, int height, int layers, int mips, int usage, boolean shaderWrite) {
		if (width < 1 || height < 1 || layers < 1 || mips < 1 || mips > 32 - Integer.numberOfLeadingZeros(Math.max(width, height)))
			throw new IllegalArgumentException("Invalid dimensions or mip count for " + label);
		int flags = ((usage & USAGE_TEXTURE_BINDING) != 0 ? 1 : 0) | ((usage & USAGE_RENDER_ATTACHMENT) != 0 ? 4 : 0) | (shaderWrite ? 2 : 0);
		long handle = Native.textureNew(owner.context(), format.pixelFormat(), width, height, layers, mips, Math.max(1, flags), (usage & USAGE_CUBEMAP_COMPATIBLE) != 0 ? 1 : 0);
		var texture = new MetalTexture(owner, handle, usage, label, format, width, height, layers, mips);
		texture.shaderWrite = shaderWrite;
		return texture;
	}

	public long handle() {
		if (closed) throw new IllegalStateException("Closed Metal texture " + label);
		return handle;
	}
	public MetalFormat getFormat() { return format; }
	public String getLabel() { return label; }
	public int usage() { return usage; }
	public int getMipLevels() { return mips; }
	public int getDepthOrLayers() { return layers; }
	public int getWidth(int mip) { return Math.max(1, width >> java.util.Objects.checkIndex(mip, mips)); }
	public int getHeight(int mip) { return Math.max(1, height >> java.util.Objects.checkIndex(mip, mips)); }
	public View view(int baseMip, int levels) { return new View(encoder, this, baseMip, levels); }

	void makeResident() {
		if (resident || !Native.textureResident(encoder.context(), handle(), 1)) return;
		resident = true;
		for (int i = 0; i < mips; i++) residentBytes += (long)getWidth(i) * getHeight(i) * layers * format.blockSize();
		residentBytesTotal += residentBytes;
		if (++residentCount % 100 == 0) System.out.println("mcopt-metal: " + residentCount + " animation frame textures resident, " + residentBytesTotal / 1024 + " KB");
	}
	static long[] residentAnimation() { return new long[]{residentCount, residentBytesTotal}; }

	boolean hasPendingClear() {
		return this.pendingColorClear != null || !Double.isNaN(this.pendingDepthClear);
	}
	public boolean isClosed() {
		return this.closed;
	}

	@Override
	public void close() {
		if (!this.closed) {
			this.closed = true;
			if (this.resident) {
				Native.textureResident(this.encoder.context(), this.handle, 0);
				residentBytesTotal -= residentBytes;
				residentCount--;
			}
			this.encoder.releaseLater(this.handle);
		}
	}

	public static final class View implements AutoCloseable {
		private final MetalTexture texture;
		private final int baseMip, mips;
		final long handle;
		private final boolean ownsHandle;
		private final MetalResourceOwner encoder;
		private boolean closed;

		View(MetalResourceOwner encoder, MetalTexture texture, int baseMip, int mips) {
			if (mips == 0 || texture.isClosed()) throw new IllegalArgumentException("Empty texture view or closed texture");
			java.util.Objects.checkFromIndexSize(baseMip, mips, texture.mips);
			this.texture = texture; this.baseMip = baseMip; this.mips = mips;
			this.encoder = encoder;
			// A view of the whole texture is the texture itself; only sub-ranges need a real MTLTexture view.
			this.ownsHandle = baseMip != 0 || mips != texture.getMipLevels();
			this.handle = this.ownsHandle ? Native.textureView(texture.handle, baseMip, mips) : texture.handle;
			if (handle == 0) throw new OutOfMemoryError("Metal mip view");
		}

		public MetalTexture texture() { return texture; }
		MetalTexture metalTexture() { return texture; }
		public int baseMipLevel() { return baseMip; }
		public int mipLevels() { return mips; }
		public int getWidth(int level) { return texture.getWidth(baseMip + java.util.Objects.checkIndex(level, mips)); }
		public int getHeight(int level) { return texture.getHeight(baseMip + java.util.Objects.checkIndex(level, mips)); }
		public boolean isClosed() {
			return this.closed || this.texture().isClosed();
		}

		@Override
		public void close() {
			if (!this.closed) {
				this.closed = true;
				if (this.ownsHandle) this.encoder.releaseLater(this.handle);
			}
		}
	}

	static MetalTexture of(MetalTexture.View view) {
		return view.texture();
	}
}
