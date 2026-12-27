/*
 * Copyright 2026 mcopt-shade contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package mcopt.metal.shade.vl;

import static mcopt.metal.bindings.MetalLibrary.bind;

import java.lang.invoke.MethodHandle;


/** Downcalls into native/mcvl.m (pointers cross as longs). */
final class VlNative {
	private static final MethodHandle NEW = bind("mc_vl_new", long.class, long.class, long.class, int.class, long.class, int.class);
	private static final MethodHandle RENDER = bind("mc_vl_render", int.class, long.class, long.class, long.class, long.class, long.class, long.class, long.class, int.class, int.class, int.class,
		int.class, int.class, int.class, long.class, int.class);
	private static final MethodHandle CANOPY = bind("mc_vl_canopy", void.class, long.class, long.class);
	private static final MethodHandle FREE = bind("mc_vl_free", void.class, long.class);
	private static final MethodHandle TIMES = bind("mc_vl_times", void.class, long.class, long.class);
	private static final MethodHandle OUTPUTS = bind("mc_vl_outputs", void.class, long.class, long.class);

	private VlNative() {
	}

	private static RuntimeException rethrow(Throwable t) {
		if (t instanceof RuntimeException r) return r;
		if (t instanceof Error e) throw e;
		return new IllegalStateException(t);
	}

	/** flags: 1 lossy VL targets, 2 HDR (M2 composite and ShadeGpu.scene.y). */
	static long create(long ctx, long source, int flags, long err, int errCap) {
		try {
			return (long) NEW.invokeExact(ctx, source, flags, err, errCap);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	/** width x height: the VL targets' size; liveWidth x liveHeight the part of them this frame covers (VlParams.size.xy). */
	static int render(long enc, long state, long color, long depth, long lodColor, long lodDepth, long params, int paramBytes, int width, int height, int liveWidth, int liveHeight,
		int flags, long err, int errCap) {
		try {
			return (int) RENDER.invokeExact(enc, state, color, depth, lodColor, lodDepth, params, paramBytes, width, height, liveWidth, liveHeight, flags, err, errCap);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static void canopy(long state, long out) {
		try {
			CANOPY.invokeExact(state, out);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	/** out: 4 floats, average GPU ms of march, temporal, composite since the last call, and the frame count. */
	static void times(long state, long out) {
		try {
			TIMES.invokeExact(state, out);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	/** out: 2 pointers, the fold outputs of the last render (light + T, the matching history). */
	static void outputs(long state, long out) {
		try {
			OUTPUTS.invokeExact(state, out);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}

	static void free(long state) {
		try {
			FREE.invokeExact(state);
		} catch (Throwable t) {
			throw rethrow(t);
		}
	}
}
