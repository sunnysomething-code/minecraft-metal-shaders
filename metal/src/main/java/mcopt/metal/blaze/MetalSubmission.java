// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import java.util.ArrayDeque;
import java.util.Objects;
import mcopt.metal.MetalResourceOwner;
import mcopt.metal.bindings.MetalCalls;

/** Single-render-thread, ordered retirement of upstream Metal command buffers and acquired drawables. */
public final class MetalSubmission implements MetalResourceOwner, AutoCloseable {
	private final long context;
	private final long[] commands, drawables;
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

	public long recordingIndex() { return submitted + 1; }
	public long completedIndex() { return completed; }

	public long encoder() {
		if (encoder == 0) throw new IllegalStateException("Metal encoder is closed");
		return encoder;
	}

	/** Takes ownership of the retained drawable that was passed to mc_present, or zero for a headless/queued frame. */
	public void submit(long drawable, int limit) {
		if (limit < 0 || limit >= commands.length) throw new IllegalArgumentException("Invalid in-flight limit");
		int tail = (first + count) % commands.length;
		long command = MetalCalls.mc_enc_commit(encoder());
		if (command == 0) {
			MetalCalls.mc_release(drawable);
			throw new IllegalStateException("Metal command buffer submission failed");
		}
		commands[tail] = command;
		drawables[tail] = drawable;
		count++;
		submitted++;
		while (count > limit) retire();
	}

	private void retire() {
		long command = commands[first];
		MetalCalls.mc_cmd_wait(command);
		MetalCalls.mc_release(drawables[first]);
		drawables[first] = 0;
		commands[first] = 0;
		first = (first + 1) % commands.length;
		count--;
		// MTLCommandBufferStatusError is complete for scheduling purposes, but its output is invalid.
		int status = MetalCalls.mc_blaze_command_status(command);
		MetalCalls.mc_release(command);
		finishRetirements(++completed);
		if (status == 5) throw new IllegalStateException("Metal reported a GPU command buffer error");
	}

	public void drain() {
		if (!retirements.isEmpty() || MetalCalls.mc_enc_empty(encoder()) == 0) submit(0, commands.length - 1);
		while (count > 0) retire();
	}

	@Override
	public void close() {
		if (encoder == 0) return;
		try {
			drain();
		} finally {
			// Release every retained command and drawable even if an earlier submission failed.
			while (count > 0) {
				MetalCalls.mc_cmd_wait(commands[first]);
				MetalCalls.mc_release(drawables[first]);
				MetalCalls.mc_release(commands[first]);
				first = (first + 1) % commands.length;
				count--;
			}
			MetalCalls.mc_blaze_encoder_free(encoder);
			encoder = 0;
			finishRetirements(Long.MAX_VALUE);
		}
	}
}
