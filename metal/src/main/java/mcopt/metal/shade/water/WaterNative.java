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
package mcopt.metal.shade.water;

import mcopt.metal.bindings.MetalLibrary;

import java.lang.invoke.MethodHandle;


/** Downcalls into native/mcwater.m (linked into libmcmetal; pointers cross as longs, like Native). */
final class WaterNative {
	private static final MethodHandle NEW = MetalLibrary.bind("mc_water_new", long.class, long.class);
	private static final MethodHandle PARAMS = MetalLibrary.bind("mc_water_params", void.class, long.class, long.class);
	private static final MethodHandle BIND = MetalLibrary.bind("mc_water_bind", void.class, long.class);
	private static final MethodHandle SCENE_COPY = MetalLibrary.bind("mc_water_scene_copy", long.class, long.class);
	private static final MethodHandle DEPTH_COPY = MetalLibrary.bind("mc_water_depth_copy", long.class, long.class);
	private static final MethodHandle CAPTURE = MetalLibrary.bind("mc_water_capture", int.class, long.class, long.class);
	private static final MethodHandle WAVES = MetalLibrary.bind("mc_water_waves", long.class, long.class, long.class, int.class);
	private static final MethodHandle WAVES_DETAIL = MetalLibrary.bind("mc_water_waves_detail", long.class, long.class, long.class, int.class);
	private static final MethodHandle WAVES_SWELL = MetalLibrary.bind("mc_water_waves_swell", long.class, long.class, long.class, int.class);
	private static final MethodHandle SET_HZ = MetalLibrary.bind("mc_water_set_hz", void.class, long.class, long.class);
	private static final MethodHandle SET_PYR = MetalLibrary.bind("mc_water_set_pyr", void.class, long.class, long.class, long.class);
	private static final MethodHandle WAVES_DONE = MetalLibrary.bind("mc_water_waves_done", void.class, long.class, long.class);
	private static final MethodHandle WAVES_KEEP = MetalLibrary.bind("mc_water_waves_keep", void.class, long.class);

	private WaterNative() {
	}

	private static RuntimeException rethrow(Throwable t) {
		if (t instanceof RuntimeException r) return r;
		if (t instanceof Error e) throw e;
		return new IllegalStateException(t);
	}

	static long create(long ctx) { try { return (long) NEW.invokeExact(ctx); } catch (Throwable t) { throw rethrow(t); } }
	/** params: the address of 40 floats (still, flow, state, tune, swell, swell2, swell3, rhist, mirror, far: water.metal ShadeWaterParams). */
	static void params(long state, long params) { try { PARAMS.invokeExact(state, params); } catch (Throwable t) { throw rethrow(t); } }
	static void bind(long enc) { try { BIND.invokeExact(enc); } catch (Throwable t) { throw rethrow(t); } }
	static long sceneCopy(long state) { try { return (long) SCENE_COPY.invokeExact(state); } catch (Throwable t) { throw rethrow(t); } }
	static long depthCopy(long state) { try { return (long) DEPTH_COPY.invokeExact(state); } catch (Throwable t) { throw rethrow(t); } }
	static int capture(long enc, long state) { try { return (int) CAPTURE.invokeExact(enc, state); } catch (Throwable t) { throw rethrow(t); } }
	static long waves(long ctx, long state, int size) { try { return (long) WAVES.invokeExact(ctx, state, size); } catch (Throwable t) { throw rethrow(t); } }
	static long wavesDetail(long ctx, long state, int size) { try { return (long) WAVES_DETAIL.invokeExact(ctx, state, size); } catch (Throwable t) { throw rethrow(t); } }
	static long wavesSwell(long ctx, long state, int size) { try { return (long) WAVES_SWELL.invokeExact(ctx, state, size); } catch (Throwable t) { throw rethrow(t); } }
	static void setHz(long state, long pso) { try { SET_HZ.invokeExact(state, pso); } catch (Throwable t) { throw rethrow(t); } }
	static void setPyr(long state, long pso, long pso2) { try { SET_PYR.invokeExact(state, pso, pso2); } catch (Throwable t) { throw rethrow(t); } }
	static void wavesKeep(long state) { try { WAVES_KEEP.invokeExact(state); } catch (Throwable t) { throw rethrow(t); } }
	static void wavesDone(long enc, long state) { try { WAVES_DONE.invokeExact(enc, state); } catch (Throwable t) { throw rethrow(t); } }
}
