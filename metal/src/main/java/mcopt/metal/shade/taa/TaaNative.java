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
package mcopt.metal.shade.taa;

import static mcopt.metal.bindings.MetalLibrary.bind;

import java.lang.invoke.MethodHandle;


/** Downcalls into native/mctaa.m (linked into libmcmetal with the backend; pointers cross as longs). */
final class TaaNative {
	private static final MethodHandle NEW = bind("mc_taa_new", long.class, long.class, long.class, int.class, long.class, int.class);
	private static final MethodHandle RESIZE = bind("mc_taa_resize", int.class, long.class, long.class, int.class, int.class);
	private static final MethodHandle RESOLVE = bind("mc_taa_resolve", void.class, long.class, long.class, long.class, long.class, long.class, long.class, long.class, int.class);
	private static final MethodHandle MOVERS = bind("mc_taa_movers", void.class, long.class, long.class, int.class);
	private static final MethodHandle HISTORY = bind("mc_taa_history", long.class, long.class);
	private static final MethodHandle HISTORY_DEPTH = bind("mc_taa_history_depth", long.class, long.class);
	private static final MethodHandle FREE = bind("mc_taa_free", void.class, long.class);

	private TaaNative() {
	}

	private static RuntimeException rethrow(Throwable t) {
		if (t instanceof RuntimeException r) return r;
		if (t instanceof Error e) throw e;
		return new IllegalStateException(t);
	}

	static long create(long ctx, long source, int flags, long err, int errCap) { try { return (long) NEW.invokeExact(ctx, source, flags, err, errCap); } catch (Throwable t) { throw rethrow(t); } }
	static int resize(long taa, long ctx, int width, int height) { try { return (int) RESIZE.invokeExact(taa, ctx, width, height); } catch (Throwable t) { throw rethrow(t); } }
	static void resolve(long enc, long taa, long color, long depth, long reactive, long dst, long params, int length) { try { RESOLVE.invokeExact(enc, taa, color, depth, reactive, dst, params, length); } catch (Throwable t) { throw rethrow(t); } }
	static void movers(long taa, long data, int length) { try { MOVERS.invokeExact(taa, data, length); } catch (Throwable t) { throw rethrow(t); } }
	static long history(long taa) { try { return (long) HISTORY.invokeExact(taa); } catch (Throwable t) { throw rethrow(t); } }
	static long historyDepth(long taa) { try { return (long) HISTORY_DEPTH.invokeExact(taa); } catch (Throwable t) { throw rethrow(t); } }
	static void free(long taa) { try { FREE.invokeExact(taa); } catch (Throwable t) { throw rethrow(t); } }
}
