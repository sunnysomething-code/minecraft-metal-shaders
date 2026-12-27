// SPDX-License-Identifier: Apache-2.0
package probe;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Locale;
import mcopt.metal.MetalBackend;
import mcopt.metal.MetalBridge;
import mcopt.metal.bindings.MetalCalls;

/** Non-shipping probe. Call on the render thread after every presentation.
 * Includes loading and menus, never use these intervals as a steady FPS benchmark. */
public final class LifecycleProbe {
	private static final long[] intervals = new long[65536];
	private static int count;
	private static long start, last;

	public static void frame() {
		long now = System.nanoTime();
		if (last == 0) {
			start = last = now;
			return;
		}
		intervals[count++] = now - last;
		last = now;
		if (now - start < 10_000_000_000L && count < intervals.length) return;

		Arrays.sort(intervals, 0, count);
		var runtime = Runtime.getRuntime();
		long gc = 0, collections = 0;
		for (var collector : ManagementFactory.getGarbageCollectorMXBeans()) {
			gc += Math.max(0, collector.getCollectionTime());
			collections += Math.max(0, collector.getCollectionCount());
		}
		long direct = 0;
		for (var pool : ManagementFactory.getPlatformMXBeans(java.lang.management.BufferPoolMXBean.class))
			if (pool.getName().equals("direct")) direct = pool.getMemoryUsed();
		System.out.printf(Locale.ROOT,
			"PROBE lifecycle wall=%d frames=%d p50Ms=%.2f p99Ms=%.2f maxMs=%.2f heapMiB=%d committedMiB=%d directMiB=%d gcMs=%d collections=%d gpuMiB=%d thermal=%d%n",
			System.currentTimeMillis(), count, intervals[count / 2] / 1e6,
			intervals[count * 99 / 100] / 1e6, intervals[count - 1] / 1e6,
			(runtime.totalMemory() - runtime.freeMemory()) >> 20, runtime.totalMemory() >> 20,
			direct >> 20, gc, collections, MetalBridge.deviceAllocated(MetalBackend.context()) >> 20,
			MetalCalls.mc_thermal_state());
		count = 0;
		start = now;
	}
}
