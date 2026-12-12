package mcopt.metal.lod;

import java.util.WeakHashMap;
import net.minecraft.world.level.levelgen.NoiseRouter;

/** One copied router per seeded world. Never mutate the original or share NoiseChunk's interpolation caches. */
public final class GenServerNoise {
	private static final WeakHashMap<NoiseRouter, NoiseRouter> COPIES = new WeakHashMap<>();
	private GenServerNoise() {}

	public static synchronized NoiseRouter wrap(NoiseRouter original) {
		if (LodNativeNoise.SERVER_BACKEND == null) return original;
		return COPIES.computeIfAbsent(original, router -> router.mapAll(new LodNativeNoise.Copier(LodNativeNoise.SERVER)));
	}
}
