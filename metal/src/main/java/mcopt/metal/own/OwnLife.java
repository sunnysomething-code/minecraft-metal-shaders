package mcopt.metal.own;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk;

/** Diagnostics for the 1.20.1 rebuild completion and reset critical sections. */
public final class OwnLife {
	private OwnLife() {}

	public static final boolean CHECK = Boolean.getBoolean("mcopt.own.int.lifeCheck");
	private static final int DELAY_EVERY, DELAY_US;
	static {
		String[] d = System.getProperty("mcopt.own.int.lifeDelay", "0:0").split(":");
		DELAY_EVERY = Integer.parseInt(d[0]);
		DELAY_US = d.length > 1 ? Integer.parseInt(d[1]) : 0;
	}
	private static final Map<Object, Long> ORIGINS = Collections.synchronizedMap(new WeakHashMap<>());
	private static final AtomicLong STORES = new AtomicLong(), SUPPRESSED = new AtomicLong();
	private static long frames;

	public static void published(Object mesh, long origin) {
		if (CHECK) ORIGINS.put(mesh, origin);
	}

	public static void cancelled() {
		if (CHECK) SUPPRESSED.incrementAndGet();
	}

	public static void scan(RenderChunk[] sections) {
		if (!CHECK || ++frames % 256 != 0) return;
		int stale = 0;
		for (RenderChunk section : sections) {
			Long origin = ORIGINS.get(section.getCompiledChunk());
			if (origin != null && origin != section.getOrigin().asLong()) stale++;
		}
		System.out.println("mcopt-own-life: cancelled builds " + SUPPRESSED.get() + ", stale resident meshes " + stale);
	}

	public static void delay() {
		if (DELAY_EVERY > 0 && STORES.incrementAndGet() % DELAY_EVERY == 0) {
			try {
				Thread.sleep(DELAY_US / 1000, (DELAY_US % 1000) * 1000);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}
	}
	// ---- -Dmcopt.own.int.lifeLockStats: reset()'s wait for and hold of the dispatcher lock (render thread), windows of up to 8192 ----

	public static final boolean LOCK_STATS = Boolean.getBoolean("mcopt.own.int.lifeLockStats");
	private static final long[] waitNs = new long[8192], holdNs = new long[8192];
	private static int lockN;
	private static long lockWindowStart, lockTotal, lockMaxWait, lockMaxHold;

	public static synchronized void lockStats(long wait, long hold) {
		if (lockN < waitNs.length) {
			waitNs[lockN] = wait;
			holdNs[lockN] = hold;
			lockN++;
		}
		lockTotal++;
		lockMaxWait = Math.max(lockMaxWait, wait);
		lockMaxHold = Math.max(lockMaxHold, hold);
		long now = System.nanoTime();
		if (lockWindowStart == 0) lockWindowStart = now;
		if (lockN == waitNs.length || now - lockWindowStart > 2_000_000_000L && lockN >= 50) {
			long[] w = java.util.Arrays.copyOf(waitNs, lockN), h = java.util.Arrays.copyOf(holdNs, lockN);
			java.util.Arrays.sort(w);
			java.util.Arrays.sort(h);
			System.out.printf("mcopt-own-life-lock: %d resets in %.1f s: wait us p50 %.1f p99 %.1f max %.1f | hold us p50 %.1f p99 %.1f max %.1f | run max wait %.1f hold %.1f (%d resets)%n",
				lockN, (now - lockWindowStart) / 1e9, w[lockN / 2] / 1e3, w[Math.min(lockN - 1, lockN * 99 / 100)] / 1e3, w[lockN - 1] / 1e3,
				h[lockN / 2] / 1e3, h[Math.min(lockN - 1, lockN * 99 / 100)] / 1e3, h[lockN - 1] / 1e3, lockMaxWait / 1e3, lockMaxHold / 1e3, lockTotal);
			lockN = 0;
			lockWindowStart = now;
		}
	}

	// ---- -Dmcopt.own.int.lifeThrowTest=N (test only): the N-th reset throws inside the wrapped body; the wrapper checks the lock after ----

	public static final int THROW_TEST = Integer.getInteger("mcopt.own.int.lifeThrowTest", 0);
	private static final AtomicLong RESETS = new AtomicLong();

	public static final class TestException extends RuntimeException {
		TestException() {
			super("mcopt-own-life: reset exception test", null, false, false);
		}
	}

	public static void maybeThrow() {
		if (THROW_TEST > 0 && RESETS.incrementAndGet() == THROW_TEST) throw new TestException();
	}

}
