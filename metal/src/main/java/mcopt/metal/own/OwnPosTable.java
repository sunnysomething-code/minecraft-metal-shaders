package mcopt.metal.own;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.lwjgl.system.MemoryUtil;

/**
 * -Dmcopt.own.mesh.exactPos=true (with -Dmcopt.own.compact): exact vertex positions in the 16-byte compact vertex. A coordinate on
 * the 1/2048-block grid in [-1, 17) keeps a direct code. Reserve a block of overhang on each side of the section.
 * Other values index immutable floats at the start of the arena. A small part of the table covers unusually wide
 * models even after saturation. No live mesh ever has its code reassigned, including across arena renewals.
 */
final class OwnPosTable {
	static final boolean ON = Boolean.getBoolean("mcopt.own.mesh.exactPos") && Boolean.getBoolean("mcopt.own.compact");
	static final int BIAS = ON ? 1 : 8;
	static final int BASE = 18 * 2048, SIZE = 65536 - BASE, UNITS = SIZE * 4 / 64;
	private static final int SIDE = 7 * 256, RESERVED = SIDE * 2;
	static final int CAPACITY = SIZE - RESERVED;
	private static final ConcurrentHashMap<Integer, Integer> CODES = new ConcurrentHashMap<>();
	private static final float[] VALUES = new float[SIZE];
	private static volatile int count = RESERVED;
	static {
		for (int i = 0; i < SIDE; i++) {
			VALUES[i] = -8f + i / 256f;
			VALUES[SIDE + i] = 17f + i / 256f;
		}
	}
	private static final AtomicLong OVERFLOW = new AtomicLong();
	private static final AtomicLong LOG_AT = new AtomicLong(System.nanoTime());
	private static long syncLogAt;

	private OwnPosTable() {
	}

	/** The compact code of section-relative coordinate p. */
	static int encode(float p) {
		int g = Math.round(p * 2048f) + 2048;
		if (g >= 0 && g < BASE && g / 2048f - 1f == p) return g;
		// Exact multiples of 1/256 outside the fast range already have immutable entries.
		if (p < -1f || p >= 17f) {
			int wide = wideCode(p);
			if (VALUES[wide - BASE] == p) return wide;
		}
		Integer c = CODES.get(Float.floatToRawIntBits(p));
		// A concurrent map hit can precede publication of the new arena prefix.
		if (c != null && c - BASE < count) return c;
		if (count == SIZE) return fallback(p, g);
		synchronized (VALUES) {
			c = CODES.get(Float.floatToRawIntBits(p));
			if (c != null) return c;
			int i = count;
			if (i >= SIZE) return fallback(p, g);
			VALUES[i] = p;
			CODES.put(Float.floatToRawIntBits(p), BASE + i);
			count = i + 1;
			return BASE + i;
		}
	}

	private static int wideCode(float p) {
		return p < -1f ? BASE + Math.max(0, Math.min(SIDE - 1, Math.round((p + 8f) * 256f)))
			: BASE + SIDE + Math.max(0, Math.min(SIDE - 1, Math.round((p - 17f) * 256f)));
	}

	private static int fallback(float p, int grid) {
		// A concurrent last insertion may have occurred between the first lookup and the count read.
		Integer last = CODES.get(Float.floatToRawIntBits(p));
		if (last != null) return last;
		long n = OVERFLOW.incrementAndGet(), next = LOG_AT.get(), now = System.nanoTime();
		if (now - next >= 0 && LOG_AT.compareAndSet(next, now + 5_000_000_000L))
			System.out.println("mcopt-own mesh exactPos: table full (" + CAPACITY + "), " + n + " coordinates rounded to the grid");
		if (grid < 0 || grid >= BASE) return wideCode(p);
		return grid;
	}

	/** The coordinate of code c (CPU side, as the shader decodes it). */
	static float decode(int c) {
		return c >= BASE && ON ? VALUES[c - BASE] : c / 2048f - BIAS;
	}

	/**
	 * Copies entries [from, count) into the arena at address a (its first UNITS units) and returns the new count; the render
	 * thread calls it after applying the frame's publish events (each event was queued after the entries its quads use).
	 */
	static int sync(long a, int from) {
		int n = count;
		if (n != from) {
			long now = System.nanoTime();
			if (now > syncLogAt) {
				syncLogAt = now + 5_000_000_000L;
				System.out.println("mcopt-own mesh exactPos: table " + (n - RESERVED) + " of " + CAPACITY + " entries, " + OVERFLOW.get() + " rounded");
			}
		}
		for (int i = from; i < n; i++) MemoryUtil.memPutFloat(a + 4L * i, VALUES[i]);
		return n;
	}

	static int size() {
		return count;
	}
}
