package mcopt.metal.own;

import java.util.Arrays;
import java.util.BitSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.lwjgl.system.MemoryUtil;

/**
 * -Dmcopt.own.mesh.exactPos=true (with -Dmcopt.own.compact): exact vertex positions in the 16-byte compact vertex. A coordinate on
 * the 1/2048-block grid in [-1, 17) keeps a direct code. Reserve a block of overhang on each side of the section.
 * Other values index floats pinned for the lifetime of the mesh at the start of the arena. A small part of the table covers unusually wide
 * models even after saturation. No live mesh ever has its code reassigned, including across arena renewals.
 */
public final class OwnPosTable {
	static final boolean ON = Boolean.getBoolean("mcopt.own.mesh.exactPos") && Boolean.getBoolean("mcopt.own.compact");
	static final int BIAS = ON ? 1 : 8;
	static final int BASE = 18 * 2048, SIZE = 65536 - BASE, UNITS = SIZE * 4 / 64;
	private static final int SIDE = 7 * 256, RESERVED = SIDE * 2;
	static final int CAPACITY = SIZE - RESERVED;
	private static final ConcurrentHashMap<Integer, Entry> CODES = new ConcurrentHashMap<>();
	private static final Entry[] entries = new Entry[SIZE];
	private static final BitSet changed = new BitSet(SIZE);
	private static volatile boolean needsPatch;
	private static int cursor = RESERVED;
	private static volatile boolean canRecycle = true;
	private static long recycled;

	// A slot changes owners only after its last mesh has retired. Each incarnation
	// has its own counter, so a stale concurrent map read cannot pin a replacement.
	private static final class Entry extends AtomicInteger {
		final int index;
		Entry(int index) { this.index = index; }
		boolean pin(Build build) {
			if (build != null && build.seen.get(index)) return true;
			for (;;) {
				int n = get();
				if (n < 0) return false;
				if (n == Integer.MAX_VALUE) return true;
				// Standalone encoders have no mesh retirement signal. Preserve their codes.
				if (compareAndSet(n, build == null ? Integer.MAX_VALUE : n + 1)) {
					if (build != null) build.add(this);
					return true;
				}
			}
		}
		void unpin() {
			for (;;) {
				int n = get();
				if (n == Integer.MAX_VALUE) return;
				if (n <= 0) throw new IllegalStateException("Unowned compact position");
				if (compareAndSet(n, n - 1)) {
					if (n == 1 && count == SIZE) canRecycle = true;
					return;
				}
			}
		}
	}

	private static final ThreadLocal<Build> CURRENT = new ThreadLocal<>();
	private static final ThreadLocal<BitSet> SCRATCH = ThreadLocal.withInitial(() -> new BitSet(SIZE));

	/** Covers the synchronous rebuild, including the interval before an OwnMesh
	 * exists. Every mesh created in that scope takes another reference. */
	public static final class Build implements AutoCloseable {
		private Build parent;
		private BitSet seen;
		private Entry[] pins;
		private int size;
		private final AtomicInteger owners = new AtomicInteger(1);

		private Build() {
			parent = CURRENT.get();
			seen = parent == null ? SCRATCH.get() : new BitSet(SIZE);
			CURRENT.set(this);
		}
		private void add(Entry e) {
			if (pins == null) pins = new Entry[8];
			if (size == pins.length) pins = Arrays.copyOf(pins, size * 2);
			pins[size++] = e;
			seen.set(e.index);
		}
		@Override public void close() {
			if (CURRENT.get() != this) throw new IllegalStateException("Unbalanced position build");
			CURRENT.set(parent);
			parent = null;
			seen.clear();
			seen = null;
			release();
		}
		void release() {
			int n = owners.decrementAndGet();
			if (n < 0) throw new IllegalStateException("Duplicate position release");
			if (n == 0) {
				for (int i = 0; i < size; i++) pins[i].unpin();
				pins = null;
			}
		}
	}

	public static Build beginBuild() { return ON ? new Build() : null; }

	static Build retainMesh() {
		Build build = ON ? CURRENT.get() : null;
		if (build != null) build.owners.incrementAndGet();
		return build;
	}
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
		int bits = Float.floatToRawIntBits(p);
		Build build = CURRENT.get();
		Entry entry = CODES.get(bits);
		if (entry != null && entry.pin(build)) return BASE + entry.index;
		synchronized (VALUES) {
			entry = CODES.get(bits);
			if (entry != null && entry.pin(build)) return BASE + entry.index;
			int i = count;
			if (i == SIZE) {
				i = reclaim();
				if (i < 0) return fallback(p, g);
				changed.set(i);
				recycled++;
			}
			VALUES[i] = p;
			entry = new Entry(i);
			entry.pin(build);
			entries[i] = entry;
			if (i == count) count = i + 1;
			else needsPatch = true;
			CODES.put(bits, entry);
			return BASE + i;
		}
	}

	/** Under VALUES. No eviction or scanning before capacity is reached. */
	private static int reclaim() {
		if (!canRecycle) return -1;
		canRecycle = false;
		for (int n = 0; n < CAPACITY; n++) {
			int i = cursor++;
			if (cursor == SIZE) cursor = RESERVED;
			Entry old = entries[i];
			if (old.compareAndSet(0, -1)) {
				CODES.remove(Float.floatToRawIntBits(VALUES[i]), old);
				canRecycle = true;
				return i;
			}
		}
		return -1;
	}

	private static int wideCode(float p) {
		return p < -1f ? BASE + Math.max(0, Math.min(SIDE - 1, Math.round((p + 8f) * 256f)))
			: BASE + SIDE + Math.max(0, Math.min(SIDE - 1, Math.round((p - 17f) * 256f)));
	}

	private static int fallback(float p, int grid) {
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
	 * Copies recycled slots and entries [from, count) into the arena at address a (its first UNITS units) and returns the new count; the render
	 * thread calls it after applying the frame's publish events (each event was queued after the entries its quads use).
	 */
	static int sync(long a, int from) {
		if (count == from && !needsPatch) return from;
		synchronized (VALUES) {
			int n = count;
			long now = System.nanoTime();
			if (now > syncLogAt) {
				syncLogAt = now + 5_000_000_000L;
				System.out.println("mcopt-own mesh exactPos: table " + (n - RESERVED) + " of " + CAPACITY + " entries, " + OVERFLOW.get() + " rounded, " + recycled + " recycled");
			}
			for (int i = from; i < n; i++) MemoryUtil.memPutFloat(a + 4L * i, VALUES[i]);
			for (int i = changed.nextSetBit(0); i >= 0 && i < from; i = changed.nextSetBit(i + 1))
				MemoryUtil.memPutFloat(a + 4L * i, VALUES[i]);
			changed.clear();
			needsPatch = false;
			return n;
		}
	}

	static int size() {
		return count;
	}
}
