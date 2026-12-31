// SPDX-License-Identifier: Apache-2.0
package probe;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.locks.LockSupport;

/**
 * Single-window diagnostic for the isolated route helper. Call mark at the same point
 * as the benchmark clock, before swapping. Only sample a stack after an overrun.
 * A suspended JVM may have no sample at all, so keep the independent GC/safepoint log.
 */
final class MovementWatch implements AutoCloseable {
	private static final long THRESHOLD_NS = 12_000_000L;
	private static final int MAX_SAMPLES = 96;
	private final Thread render = Thread.currentThread();
	private final Thread worker = new Thread(this::observe, "Movement overrun sampler");
	private final long[] time = new long[32768], submission = new long[time.length];
	private final long[] sampled = new long[MAX_SAMPLES];
	private final int[] interval = new int[MAX_SAMPLES];
	private final StackTraceElement[][] stacks = new StackTraceElement[MAX_SAMPLES][];
	private volatile int count;
	private volatile boolean stopped;
	private int samples;

	MovementWatch() {
		worker.setDaemon(true);
		worker.start();
	}

	void mark(long now, long submit) {
		int i = count;
		if (i == time.length) throw new IllegalStateException("Movement clock full");
		time[i] = now;
		submission[i] = submit;
		count = i + 1;
	}

	private void observe() {
		long limit = System.nanoTime() + 90_000_000_000L;
		int previous = -1, consecutive = 0;
		while (!stopped && samples < MAX_SAMPLES && System.nanoTime() < limit) {
			LockSupport.parkNanos(3_000_000L);
			int n = count;
			long now = System.nanoTime();
			if (stopped || n == 0 || now - time[n - 1] < THRESHOLD_NS) continue;
			if (n != previous) {
				previous = n;
				consecutive = 0;
			}
			if (consecutive >= 6) continue;
			StackTraceElement[] stack = render.getStackTrace();
			// A crossed boundary can put a perfectly ordinary stack in the preceding stall.
			if (stopped || count != n || stack.length == 0) continue;
			interval[samples] = n;
			sampled[samples] = now;
			stacks[samples++] = stack;
			consecutive++;
		}
	}

	@Override
	public void close() {
		stopped = true;
		LockSupport.unpark(worker);
		try {
			worker.join(1000);
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException(interrupted);
		}
		if (worker.isAlive()) throw new IllegalStateException("Sampler did not stop");
	}

	void save(Path root, String run) throws IOException {
		close();
		try (var out = Files.newBufferedWriter(root.resolve(run + "-marks.csv"), StandardOpenOption.CREATE_NEW)) {
			out.write("ns,submit\n");
			for (int i = 0; i < count; i++) out.write(time[i] + "," + submission[i] + "\n");
		}
		try (var out = Files.newBufferedWriter(root.resolve(run + "-stacks.txt"), StandardOpenOption.CREATE_NEW)) {
			for (int i = 0; i < samples; i++) {
				int n = interval[i];
				if (n >= count) continue;
				out.write("interval=" + n + " ns=" + sampled[i] + " submit=" + submission[n] + "\n");
				for (StackTraceElement frame : stacks[i]) out.write("\t" + frame + "\n");
			}
		}
	}
}
