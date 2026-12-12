package mcopt.metal.mixin.qos;

import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinWorkerThread;
import mcopt.metal.Qos;
import org.spongepowered.asm.mixin.Mixin;

/** Util.makeExecutor's 1.20.1 worker inherits onStart. QoS must be set by the worker itself. */
@Mixin(targets = "net.minecraft.Util$2")
abstract class WorkerQosMixin extends ForkJoinWorkerThread {
	protected WorkerQosMixin(ForkJoinPool pool) {
		super(pool);
	}

	@Override
	protected void onStart() {
		super.onStart();
		Qos.self("worker");
	}
}
