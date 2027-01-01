// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import com.seibel.distanthorizons.core.api.internal.chunkUpdating.ChunkPosQueue;
import java.util.concurrent.TimeUnit;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(remap = false, targets = "com.seibel.distanthorizons.core.api.internal.chunkUpdating.ChunkUpdateQueueManager")
abstract class DhQueueMixin {
	@Shadow @Final public static long UPDATE_DEBOUNCE_NANOS;
	@Shadow @Final public ChunkPosQueue preUpdateQueue;
	@Shadow @Final public ChunkPosQueue updateQueue;
	@Shadow @Final private Object queueThreadNotifier;

	// DH 3.4.0 sleeps only when both queues are empty. A nonempty queue
	// whose head is still debouncing otherwise spins for up to 250 ms.
	// Wait only on the dedicated consumer, never a producer or render thread.
	@Inject(method = "runQueueingLoop", require = 1, allow = 1, cancellable = true,
		at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/core/api/internal/chunkUpdating/ChunkUpdateQueueManager;processQueue()V"))
	private void mcopt$awaitChunkDeadline(CallbackInfo ci) {
		if (!preUpdateQueue.isEmpty() || updateQueue.isEmpty()) return;
		synchronized (queueThreadNotifier) {
			// Both enqueue paths notify this monitor after publishing. Recheck
			// under the lock so that a pending pre-update is never slept through.
			if (!preUpdateQueue.isEmpty()) return;
			var head = updateQueue.peekClosest();
			if (head == null) return;
			long remaining = UPDATE_DEBOUNCE_NANOS - (System.nanoTime() - head.firstQueuedNanoTime);
			if (remaining <= 0) return;
			try {
				// Bound the interval before DH resamples the moving player.
				TimeUnit.NANOSECONDS.timedWait(queueThreadNotifier, Math.min(remaining, 5_000_000L));
			} catch (InterruptedException shutdown) {
				Thread.currentThread().interrupt();
				ci.cancel();
			}
		}
	}
}
