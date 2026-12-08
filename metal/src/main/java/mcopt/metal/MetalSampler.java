package mcopt.metal;

import java.util.OptionalDouble;

/** Immutable sampling state with a retained MTLSamplerState and render-thread retirement. */
public final class MetalSampler implements AutoCloseable {
	private final MetalResourceOwner owner;
	private final MetalConst.Address u, v;
	private final MetalConst.Filter min, mag;
	private final int anisotropy;
	private final OptionalDouble maxLod;
	private long handle;

	private MetalSampler(MetalResourceOwner owner, long handle, MetalConst.Address u, MetalConst.Address v,
		MetalConst.Filter min, MetalConst.Filter mag, int anisotropy, OptionalDouble maxLod) {
		this.owner = owner; this.handle = handle;
		this.u = u; this.v = v; this.min = min; this.mag = mag;
		this.anisotropy = anisotropy; this.maxLod = maxLod;
	}
	public static MetalSampler create(MetalResourceOwner owner, MetalConst.Address u, MetalConst.Address v,
		MetalConst.Filter min, MetalConst.Filter mag, int anisotropy, OptionalDouble maxLod) {
		double lod = maxLod.orElse(1000.0);
		long handle = Native.samplerNew(owner.context(), MetalConst.addressMode(u), MetalConst.addressMode(v), MetalConst.filter(min),
			MetalConst.filter(mag), lod > 0.25 ? 2 : 0, Math.max(1, anisotropy), (float)Math.max(0.25, lod));
		if (handle == 0) throw new OutOfMemoryError("Metal sampler");
		return new MetalSampler(owner, handle, u, v, min, mag, anisotropy, maxLod);
	}
	public long handle() {
		if (handle == 0) throw new IllegalStateException("Metal sampler is closed");
		return handle;
	}
	public MetalConst.Address getAddressModeU() { return u; }
	public MetalConst.Address getAddressModeV() { return v; }
	public MetalConst.Filter getMinFilter() { return min; }
	public MetalConst.Filter getMagFilter() { return mag; }
	public int getMaxAnisotropy() { return anisotropy; }
	public OptionalDouble getMaxLod() { return maxLod; }
	public boolean isClosed() { return handle == 0; }
	@Override public void close() { owner.releaseLater(handle); handle = 0; }
}
