// Copyright 2026 mcopt-shade contributors. Licensed under the Apache License, Version 2.0 (LICENSE).
package mcopt.metal.shade.shadow;

import mcopt.metal.bindings.MetalLibrary;

import java.lang.invoke.MethodHandle;


/** Downcalls into mcshadow.m (in libmcmetal). Pointers cross as longs. */
final class ShadowNative {

	private static final MethodHandle NEW = MetalLibrary.bind("mc_shadow_new", long.class, long.class, long.class, int.class, int.class, int.class, long.class, int.class);
	private static final MethodHandle FREE = MetalLibrary.bind("mc_shadow_free", void.class, long.class);
	private static final MethodHandle TEXTURE = MetalLibrary.bind("mc_shadow_texture", long.class, long.class);
	private static final MethodHandle COMPARE_SAMPLER = MetalLibrary.bind("mc_shadow_compare_sampler", long.class, long.class);
	private static final MethodHandle RENDER = MetalLibrary.bind("mc_shadow_render", int.class, long.class, long.class, int.class, long.class, int.class, long.class, long.class,
		long.class, long.class, long.class, int.class, long.class, float.class, float.class);
	private static final MethodHandle ENT_RECORD = MetalLibrary.bind("mc_shadow_entity_record", int.class, long.class, long.class, long.class, int.class, int.class, int.class, long.class,
		float.class);
	private static final MethodHandle ENT_INIT = MetalLibrary.bind("mc_shadow_entity_init", int.class, long.class, long.class, int.class);
	private static final MethodHandle ENT_COMMIT = MetalLibrary.bind("mc_shadow_entity_commit", void.class, long.class, long.class);
	private static final MethodHandle ENT_RESET = MetalLibrary.bind("mc_shadow_entity_reset", void.class, long.class);
	private static final MethodHandle ENT_SHIFT = MetalLibrary.bind("mc_shadow_entity_shift", void.class, long.class, float.class, float.class, float.class, int.class);
	private static final MethodHandle ENT_COUNT = MetalLibrary.bind("mc_shadow_entity_count", int.class, long.class);
	private static final MethodHandle BIND = MetalLibrary.bind("mc_shadow_bind", void.class, long.class, long.class, int.class, int.class);
	private static final MethodHandle TINT_INIT = MetalLibrary.bind("mc_shadow_tint_init", int.class, long.class, int.class, long.class, int.class);
	private static final MethodHandle TINT_TEXTURE = MetalLibrary.bind("mc_shadow_tint_texture", long.class, long.class);
	private static final MethodHandle TINT_RENDER = MetalLibrary.bind("mc_shadow_tint_render", int.class, long.class, long.class, long.class, int.class, long.class, long.class,
		long.class, long.class, long.class, int.class, long.class, long.class, int.class);
	// M3.3: far cascade spread (second map, swap), the shadow passes' GPU timers, the lite tint map
	private static final MethodHandle RENDER_EX = MetalLibrary.bind("mc_shadow_render_ex", int.class, long.class, long.class, int.class, long.class, int.class, long.class, long.class,
		long.class, long.class, long.class, int.class, long.class, float.class, float.class, int.class, int.class, int.class, long.class);
	// v12: mcopt's own terrain as casters (mc_shadow_own_init with own's library; the per-cascade draw goes with renderEx)
	private static final MethodHandle OWN_INIT = MetalLibrary.bind("mc_shadow_own_init", int.class, long.class, long.class, int.class, int.class, long.class, int.class);
	private static final MethodHandle OWN_LIBRARY = MetalLibrary.bind("mco_library", long.class, long.class);
	private static final MethodHandle SPREAD_INIT = MetalLibrary.bind("mc_shadow_spread_init", int.class, long.class);
	private static final MethodHandle SWAP = MetalLibrary.bind("mc_shadow_swap", void.class, long.class);
	private static final MethodHandle TIMES_FRAME = MetalLibrary.bind("mc_shadow_times_frame", int.class, long.class, long.class);
	private static final MethodHandle TIMES = MetalLibrary.bind("mc_shadow_times", void.class, long.class, long.class);
	private static final MethodHandle TINT_LITE_INIT = MetalLibrary.bind("mc_shadow_tint_lite_init", long.class, long.class, int.class);
	private static final MethodHandle TINT_RENDER_EX = MetalLibrary.bind("mc_shadow_tint_render_ex", int.class, long.class, long.class, long.class, int.class, long.class, long.class,
		long.class, long.class, long.class, int.class, long.class, long.class, int.class, int.class, int.class, int.class, int.class, long.class);
	// v12: own terrain's translucent units as coloured-shadow casters (the draw goes with tintRenderEx), the rectangles it leaves
	private static final MethodHandle OWN_TINT_INIT = MetalLibrary.bind("mc_shadow_own_tint_init", int.class, long.class, long.class, int.class, int.class, long.class, int.class);
	private static final MethodHandle OWN_TINT_RECT = MetalLibrary.bind("mc_shadow_own_tint_rect", void.class, long.class, int.class, long.class);
	private static final MethodHandle DEBUG = MetalLibrary.bind("mc_shadow_debug", int.class, long.class, long.class, long.class, int.class, int.class, int.class, int.class, long.class, int.class);

	private ShadowNative() {
	}

	/** v12: own's shadow pipelines from its library (mco_library(own)); 0 = ready. */
	static int ownInit(long shadow, long own, boolean compact, boolean fat, long err, int errCap) {
		try {
			long lib = (long) OWN_LIBRARY.invokeExact(own);
			return (int) OWN_INIT.invokeExact(shadow, lib, compact ? 1 : 0, fat ? 1 : 0, err, errCap);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static long create(long ctx, long source, int resolution, int layers, int depthBits, long err, int errCap) {
		try {
			return (long) NEW.invokeExact(ctx, source, resolution, layers, depthBits, err, errCap);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static void free(long shadow) {
		try {
			FREE.invokeExact(shadow);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static long texture(long shadow) {
		try {
			return (long) TEXTURE.invokeExact(shadow);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static long compareSampler(long shadow) {
		try {
			return (long) COMPARE_SAMPLER.invokeExact(shadow);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static int render(long enc, long shadow, int layer, long cascade, int cascadeBytes, long chunks, long chunksOffset, long regions, long regionsOffset,
		long draws, int drawCount, long atlas, float slopeScale, float clamp) {
		try {
			return (int) RENDER.invokeExact(enc, shadow, layer, cascade, cascadeBytes, chunks, chunksOffset, regions, regionsOffset, draws, drawCount, atlas,
				slopeScale, clamp);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static int entityRecord(long shadow, long src, long srcOffset, int quads, int stride, int uvOffset, long texture, float cutoff) {
		try {
			return (int) ENT_RECORD.invokeExact(shadow, src, srcOffset, quads, stride, uvOffset, texture, cutoff);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static int entityInit(long shadow, long err, int errCap) {
		try {
			return (int) ENT_INIT.invokeExact(shadow, err, errCap);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static void entityCommit(long enc, long shadow) {
		try {
			ENT_COMMIT.invokeExact(enc, shadow);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static void entityReset(long shadow) {
		try {
			ENT_RESET.invokeExact(shadow);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static void entityShift(long shadow, float x, float y, float z, int clear) {
		try {
			ENT_SHIFT.invokeExact(shadow, x, y, z, clear);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static int entityCount(long shadow) {
		try {
			return (int) ENT_COUNT.invokeExact(shadow);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static void bind(long enc, long shadow, int textureSlot, int samplerSlot) {
		try {
			BIND.invokeExact(enc, shadow, textureSlot, samplerSlot);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static int debug(long enc, long shadow, long target, int x, int y, int size, int gap, long params, int paramBytes) {
		try {
			return (int) DEBUG.invokeExact(enc, shadow, target, x, y, size, gap, params, paramBytes);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	/** M3 coloured shadows: the tint map and its pipeline (0, or 1 with err filled). */
	static int tintInit(long shadow, int resolution, long err, int errCap) {
		try {
			return (int) TINT_INIT.invokeExact(shadow, resolution, err, errCap);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static long tintTexture(long shadow) {
		try {
			return (long) TINT_TEXTURE.invokeExact(shadow);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static int tintRender(long enc, long shadow, long cascade, int cascadeBytes, long chunks, long chunksOffset, long regions, long regionsOffset, long draws,
		int drawCount, long atlas, long params, int paramBytes) {
		try {
			return (int) TINT_RENDER.invokeExact(enc, shadow, cascade, cascadeBytes, chunks, chunksOffset, regions, regionsOffset, draws, drawCount, atlas, params,
				paramBytes);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	/**
	 * M3.3: render with a target (0 the bound map, 1 the back map), load (1 keep the slice's content) and a GPU timer kind
	 * (-1 none; 0 near, 1 far whole, 2 far part). own (v12): an OwnShadowDraw (mcshadow.m, ShadowPass.OWN_*) or 0.
	 */
	static int renderEx(long enc, long shadow, int layer, long cascade, int cascadeBytes, long chunks, long chunksOffset, long regions, long regionsOffset,
		long draws, int drawCount, long atlas, float slopeScale, float clamp, int target, int load, int timerKind, long own) {
		try {
			return (int) RENDER_EX.invokeExact(enc, shadow, layer, cascade, cascadeBytes, chunks, chunksOffset, regions, regionsOffset, draws, drawCount, atlas,
				slopeScale, clamp, target, load, timerKind, own);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	/** M3.3: makes the back map (0 ready, 1 failed). */
	static int spreadInit(long shadow) {
		try {
			return (int) SPREAD_INIT.invokeExact(shadow);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	/** M3.3: the back map becomes the bound one (texture() changes). */
	static void swap(long shadow) {
		try {
			SWAP.invokeExact(shadow);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	/** M3.3: starts a timed frame (0), or 1 when the GPU can't time passes. */
	static int timesFrame(long shadow, long frame) {
		try {
			return (int) TIMES_FRAME.invokeExact(shadow, frame);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	/** M3.3: the timers since the last call into out (9 floats: ms per run x4, runs x4, frames read back). */
	static void times(long shadow, long out) {
		try {
			TIMES.invokeExact(shadow, out);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	/** M3.3: the lite tint map (made on first call), 0 when it can't be made. */
	static long tintLiteInit(long shadow, int resolution) {
		try {
			return (long) TINT_LITE_INIT.invokeExact(shadow, resolution);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	/** own (v12): an OwnShadowTint (mcshadow.m, ShadowPass.OWN_TINT_*) or 0. */
	static int tintRenderEx(long enc, long shadow, long cascade, int cascadeBytes, long chunks, long chunksOffset, long regions, long regionsOffset, long draws,
		int drawCount, long atlas, long params, int paramBytes, int lite, int timerKind, int areaW, int areaH, long own) {
		try {
			return (int) TINT_RENDER_EX.invokeExact(enc, shadow, cascade, cascadeBytes, chunks, chunksOffset, regions, regionsOffset, draws, drawCount, atlas, params,
				paramBytes, lite, timerKind, areaW, areaH, own);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	/** v12: own's coloured-shadow pipelines (after tintInit) and a list of cap units; 0 = ready. */
	static int ownTintInit(long shadow, long own, boolean compact, int cap, long err, int errCap) {
		try {
			long lib = (long) OWN_LIBRARY.invokeExact(own);
			return (int) OWN_TINT_INIT.invokeExact(shadow, lib, compact ? 1 : 0, cap, err, errCap);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	/** v12: the rect slot's 5 ints into out (mc_shadow_own_tint_rect). */
	static void ownTintRect(long shadow, int slot, long out) {
		try {
			OWN_TINT_RECT.invokeExact(shadow, slot, out);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	private static RuntimeException rethrow(Throwable t) {
		if (t instanceof RuntimeException r) return r;
		if (t instanceof Error e) throw e;
		return new IllegalStateException(t);
	}
}
