package mcopt.metal.own;

import mcopt.metal.MetalBackend;
import mcopt.metal.blaze.BlazeTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;

/** 1.20.1 supplies CPU-interpolated frames through NativeImage. Preserve every tick and mip upload. */
public final class AnimCopy {
	private AnimCopy() {}

	public static final boolean ATLAS_WRITE = Boolean.getBoolean("mcopt.own.int.atlasWrite") && coresOk();
	/**
	 * -Dmcopt.own.int.animMinCores=N: atlasWrite (and with it the one-pass animation's compute copy) only on a GPU with at least N cores
	 * (IORegistry gpu-core-count, as -Dmcopt.own.frag.uoccMaxMpCores reads it; unreadable: off). Measured 2026-10-06: the M4 mini (10
	 * cores) gains +12.6% spin 1% lows, the M6 (12) neither gains nor loses, the A18 Pro Neo (5) loses ~7% of its flight 1% lows to
	 * the atlases' lost lossless compression.
	 */
	public static final int MIN_CORES = Integer.getInteger("mcopt.own.int.animMinCores", 0);

	private static boolean coresOk() {
		// (reads the property itself: ATLAS_WRITE, which calls this, is initialised before MIN_CORES)
		int min = Integer.getInteger("mcopt.own.int.animMinCores", 0);
		if (min <= 0 || !Boolean.getBoolean("mcopt.own.int.atlasWrite")) return true;
		int cores = mcopt.metal.Profile.gpuCores();
		boolean ok = cores >= min;
		System.out.println("mcopt-own: atlasWrite / one-pass animation " + (ok ? "on" : "off") + " (gpu cores " + (cores < 0 ? "unknown" : cores)
			+ (ok ? " >= " : " < ") + min + ")");
		return ok;
	}

	private static final boolean COPY = Boolean.getBoolean("mcopt.own.int.animCopy");
	private static final boolean ONE_PASS = Boolean.getBoolean("mcopt.own.int.animOnePass");
	private static final boolean BLIT = Boolean.getBoolean("mcopt.own.int.onePassBlit");

	public static BlazeTexture configure(TextureAtlas atlas, boolean alternating) {
		String path = atlas.location().getPath();
		boolean compute = ATLAS_WRITE && (path.endsWith("atlas/blocks.png") || path.endsWith("atlas/gui.png") || path.endsWith("atlas/particles.png"));
		boolean batch = COPY || ONE_PASS && (compute || BLIT);
		if (!batch && !alternating && !mcopt.metal.ResidentAnim.ON && !BlazeTexture.auditAnimations()) return null;
		BlazeTexture texture = MetalBackend.targets().image(atlas.getId());
		texture.animated(MetalBackend.encoder(), batch && compute, alternating, mcopt.metal.ResidentAnim.ON);
		return texture;
	}

	public static void finish(BlazeTexture atlas) {
		OwnTerrain terrain = OwnTerrain.get();
		atlas.endAnimation(MetalBackend.encoder(), terrain == null ? 0 : terrain.ownHandle());
	}
}
