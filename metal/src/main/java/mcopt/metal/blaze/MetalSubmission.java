// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import java.util.ArrayDeque;
import java.util.Objects;
import mcopt.metal.MetalResourceOwner;
import mcopt.metal.WaitStats;
import mcopt.metal.bindings.MetalCalls;

/** Single-render-thread, ordered retirement of upstream Metal command buffers and acquired drawables. */
public final class MetalSubmission implements MetalResourceOwner, AutoCloseable {
	public interface FrameObserver {
		void beforeCommit();
		Runnable committed(long command);
		default void closed() {}
	}

	private FrameObserver observer;
	private final long context;
	private final long[] commands, drawables;
	private final Runnable[] completions;
	private record Retirement(long submission, Runnable action) {}
	private final ArrayDeque<Retirement> retirements = new ArrayDeque<>();
	private long submitted, completed;
	private long encoder;
	private int first, count;

	public MetalSubmission(long context, int maxInFlight) {
		if (context == 0 || maxInFlight < 0) throw new IllegalArgumentException("Invalid Metal submission queue");
		this.context = context;
		commands = new long[Math.addExact(maxInFlight, 1)];
		drawables = new long[commands.length];
		completions = new Runnable[commands.length];
		encoder = MetalCalls.mc_enc_new(context);
		if (encoder == 0) throw new OutOfMemoryError("Cannot allocate Metal encoder");
	}

	@Override
	public long context() { return context; }

	@Override
	public void afterGpuFinishes(Runnable action) {
		Objects.requireNonNull(action);
		if (encoder == 0) action.run();
		else retirements.addLast(new Retirement(submitted + 1, action));
	}

	private void finishRetirements(long through) {
		Throwable failure = null;
		while (!retirements.isEmpty() && retirements.peek().submission() <= through) {
			try {
				retirements.removeFirst().action().run();
			} catch (RuntimeException | Error error) {
				if (failure == null) failure = error;
				else failure.addSuppressed(error);
			}
		}
		if (failure instanceof Error error) throw error;
		if (failure instanceof RuntimeException error) throw error;
	}

	public void observe(FrameObserver observer) {
		if (this.observer != null) throw new IllegalStateException("Metal frame observer already attached");
		this.observer = Objects.requireNonNull(observer);
	}
	public long recordingIndex() { return submitted + 1; }
	public long completedIndex() { return completed; }

	/** Keep at most one earlier atlas batch in flight while the CPU fills the next. */
	void submitAtlasBatch() { submit(0, Math.min(1, commands.length - 1)); }

	public long encoder() {
		if (encoder == 0) throw new IllegalStateException("Metal encoder is closed");
		return encoder;
	}

	/** Takes ownership of the retained drawable that was passed to mc_present, or zero for a headless/queued frame. */
	public void submit(long drawable, int limit) {
		if (limit < 0 || limit >= commands.length) throw new IllegalArgumentException("Invalid in-flight limit");
		int tail = (first + count) % commands.length;
		long command;
		try {
			if (observer != null) observer.beforeCommit();
			command = MetalCalls.mc_enc_commit(encoder());
		} catch (RuntimeException | Error failure) {
			MetalCalls.mc_release(drawable);
			throw failure;
		}
		if (command == 0) {
			MetalCalls.mc_release(drawable);
			throw new IllegalStateException("Metal command buffer submission failed");
		}
		commands[tail] = command;
		drawables[tail] = drawable;
		count++;
		submitted++;
		if (observer != null) completions[tail] = observer.committed(command);
		while (count > limit) retire(WaitStats.INFLIGHT);
	}

	private void retire(int site) {
		long command = commands[first];
		Runnable completion = completions[first];
		completions[first] = null;
		long start = WaitStats.ON ? System.nanoTime() : 0;
		MetalCalls.mc_cmd_wait(command);
		if (WaitStats.ON) WaitStats.wait(site, System.nanoTime() - start, submitted - (completed + 1));
		MetalCalls.mc_release(drawables[first]);
		drawables[first] = 0;
		commands[first] = 0;
		first = (first + 1) % commands.length;
		count--;
		// MTLCommandBufferStatusError is complete for scheduling purposes, but its output is invalid.
		int status = MetalCalls.mc_blaze_command_status(command);
		try { finishRetirements(++completed); }
		finally {
			try { if (completion != null) completion.run(); }
			finally { MetalCalls.mc_release(command); }
		}
		if (status == 5) throw new IllegalStateException("Metal command buffer failed at submission "
			+ completed + " (submitted " + submitted + ", pending " + count + ", retirements " + retirements.size() + ")");
	}

	/** Wait for an already committed submission. Zero timeout polls; a negative timeout waits until completion. */
	public boolean await(long index, long timeoutNanos) {
		if (index > submitted) return false;
		long start = System.nanoTime();
		while (completed < index) {
			if (timeoutNanos >= 0 && MetalCalls.mc_cmd_done(commands[first]) == 0) {
				long left = timeoutNanos - (System.nanoTime() - start);
				if (left <= 0) return false;
				java.util.concurrent.locks.LockSupport.parkNanos(Math.min(left, 100_000));
			} else retire(WaitStats.FENCE);
		}
		return true;
	}

	public void drain() {
		if (!retirements.isEmpty() || MetalCalls.mc_enc_empty(encoder()) == 0) submit(0, commands.length - 1);
		while (count > 0) retire(WaitStats.DRAIN);
	}

	@Override
	public void close() {
		if (encoder == 0) return;
		try {
			drain();
		} finally {
			// Release every retained command and drawable even if an earlier submission failed.
			while (count > 0) {
				try { retire(WaitStats.DRAIN); }
				catch (RuntimeException error) { System.err.println("[mcopt] Metal queue teardown: " + error); }
			}
			MetalCalls.mc_blaze_encoder_free(encoder);
			encoder = 0;
			try {
				finishRetirements(Long.MAX_VALUE);
			} finally {
				if (observer != null) observer.closed();
				observer = null;
			}
		}
	}
}
