// SPDX-License-Identifier: Apache-2.0
package probe;

import java.lang.management.BufferPoolMXBean;
import java.lang.management.ManagementFactory;
import java.util.Collection;
import mcopt.metal.MetalBackend;
import mcopt.metal.MetalBridge;
import mcopt.metal.blaze.MetalSubmission;

/** Non-shipping, render-thread-only observation just before screenshot readback.
 * Never force a GPU drain or Java GC to obtain a cleaner sample. */
public final class RetirementProbe {
	private static Object read(MetalSubmission owner, String name) throws ReflectiveOperationException {
		var field = MetalSubmission.class.getDeclaredField(name);
		field.setAccessible(true);
		return field.get(owner);
	}

	public static void snapshot(String image) throws ReflectiveOperationException {
		var owner = MetalBackend.submission();
		long submitted = (Long) read(owner, "submitted");
		long completed = (Long) read(owner, "completed");
		int pending = (Integer) read(owner, "count");
		int deferred = ((Collection<?>) read(owner, "retirements")).size();
		if (submitted - completed != pending || pending < 0) throw new AssertionError("Submission accounting");
		long direct = ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class).stream()
			.filter(pool -> pool.getName().equals("direct")).mapToLong(BufferPoolMXBean::getMemoryUsed).sum();
		var runtime = Runtime.getRuntime();
		System.out.println("PROBE retirement image=" + image + " wall=" + System.currentTimeMillis()
			+ " submitted=" + submitted + " completed=" + completed + " pending=" + pending
			+ " deferred=" + deferred + " direct=" + direct + " heap=" + (runtime.totalMemory() - runtime.freeMemory())
			+ " gpu=" + MetalBridge.deviceAllocated(MetalBackend.context()));
	}
}
