// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import static mcopt.metal.blaze.SpirvStage.Type.*;

public final class StageCacheChecks {
	private static void require(boolean ok, String what) {
		if (!ok) throw new AssertionError(what);
	}

	public static void verify() {
		String body = "#version 150\nvoid main() {}";
		var cache = new BlazeStageCache(2, 1 << 20);
		var vs = cache.compile(VERTEX, "first", body);
		var fs = cache.compile(FRAGMENT, "second", body);
		require(vs != fs && vs.type() == VERTEX && fs.type() == FRAGMENT, "stage type");
		require(cache.compile(VERTEX, "reload", new String(body)) == vs, "equal source");
		var view = vs.spv();
		view.getInt();
		require(view.isReadOnly() && vs.spv().position() == 0, "isolated immutable views");
		for (String name : new String[] {"broken1", "broken2"}) {
			try {
				cache.compile(VERTEX, name, body + " !!");
				throw new AssertionError("invalid source");
			} catch (IllegalArgumentException e) {
				require(e.getMessage().contains(name), "fresh error log");
			}
		}
		var edited = cache.compile(VERTEX, "edited", body.replace("{}", "{gl_Position = vec4(1.0);}"));
		require(edited != vs && cache.compile(VERTEX, "restore", body) == vs, "edit and restore");
		require(cache.compile(FRAGMENT, "evicted", body) != fs, "least recently used");
		cache.clear();
		require(cache.compile(VERTEX, "new", body) != vs, "clear");
		// Fit exactly one original stage but skip a much larger replacement.
		var small = new BlazeStageCache(4, 2 * body.length() + vs.spv().remaining());
		var one = small.compile(VERTEX, "first", body);
		String large = body + " ".repeat(4096);
		require(small.compile(VERTEX, "big", large) != small.compile(VERTEX, "big", large), "oversized");
		require(small.compile(VERTEX, "first", body) == one, "oversized does not evict");
		small.compile(FRAGMENT, "f", body);
		require(small.compile(VERTEX, "first", body) != one, "byte budget");
		System.out.println("Verified stage reuse, invalidation, errors and cache limits");
	}
}
