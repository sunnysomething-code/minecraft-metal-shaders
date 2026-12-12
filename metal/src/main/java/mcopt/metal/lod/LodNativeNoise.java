package mcopt.metal.lod;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import org.jspecify.annotations.Nullable;

/** Keep vanilla's seeded graph, spline math, shape bounds and array evaluation. Only replace noise leaves. */
final class LodNativeNoise {
	private LodNativeNoise() {
	}

	enum Backend {
		/** The game's own samplers (the copy's leaves delegate to the originals). */
		PLAIN,
		JAVA,
		VECTOR,
		NEON
	}

	/** The backend asked for, or null (off: the samplers are not even copied). */
	static final @Nullable Backend CONFIGURED = parse(System.getProperty("mcopt.lod.nativeNoise", ""));
	/** -Dmcopt.lod.nativeNoise.verify=N: every Nth volume a leaf computes is computed again by the game's sampler and compared. */
	static final int VERIFY = Integer.getInteger("mcopt.lod.nativeNoise.verify", 0);

	/** A copy's backend, read by its leaves at every call. */
	static final class Mode {
		volatile Backend backend;

		Mode(Backend b) {
			this.backend = b;
		}
	}

	/** The far terrain's copies (LodGenBench switches their backend between its phases). */
	static final Mode LOD = new Mode(CONFIGURED != null ? CONFIGURED : Backend.PLAIN);
	/**
	 * -Dmcopt.gen.nativeNoise=neon|java: the integrated server's chunk generation gets copies too (GenNoiseChunkMixin wraps the
	 * samplers NoiseChunk takes). Off by default; behaviour-identical by construction, proven on saved worlds before any default
	 * changes.
	 */
	static final @Nullable Backend SERVER_BACKEND = parse(System.getProperty("mcopt.gen.nativeNoise", ""));
	static final Mode SERVER = new Mode(SERVER_BACKEND != null ? SERVER_BACKEND : Backend.PLAIN);

	static final AtomicLong volumes = new AtomicLong(), volumePoints = new AtomicLong(), points = new AtomicLong(), verified = new AtomicLong(),
		mismatches = new AtomicLong();
	/** Volume calls by size: 1, 2-16, 17-256, 257-4096, 4097-65536, more (and their values), logged every 2^17 calls. */
	static final java.util.concurrent.atomic.AtomicLongArray sizeCalls = new java.util.concurrent.atomic.AtomicLongArray(6), sizeValues = new java.util.concurrent.atomic.AtomicLongArray(6);

	static void counted(int size) {
		long n = volumes.incrementAndGet();
		volumePoints.addAndGet(size);
		int b = size <= 1 ? 0 : size <= 16 ? 1 : size <= 256 ? 2 : size <= 4096 ? 3 : size <= 65536 ? 4 : 5;
		sizeCalls.incrementAndGet(b);
		sizeValues.addAndGet(b, size);
		if ((n & ((1 << 17) - 1)) == 0) {
			StringBuilder sb = new StringBuilder("mcopt-lod: nativeNoise volume calls by size (1 / 2-16 / 17-256 / 257-4k / 4k-64k / more): calls");
			for (int i = 0; i < 6; i++) sb.append(' ').append(sizeCalls.get(i));
			sb.append(", values");
			for (int i = 0; i < 6; i++) sb.append(' ').append(sizeValues.get(i));
			sb.append(", point calls ").append(points.get());
			System.out.println(sb);
		}
	}

	static @Nullable Backend parse(String s) {
		return switch (s.toLowerCase(Locale.ROOT)) {
			case "", "false", "off" -> null;
			case "true", "neon", "native" -> Backend.NEON;
			case "java" -> Backend.JAVA;
			case "vector" -> Backend.VECTOR;
			case "plain" -> Backend.PLAIN;
			default -> {
				System.out.println("mcopt-lod: unknown -Dmcopt.lod.nativeNoise=" + s + " (neon, java, vector): off");
				yield null;
			}
		};
	}

	/** Whether the samplers are copied (the flag is on, or the generation bench wants the backends side by side). */
	static boolean enabled() {
		return CONFIGURED != null || LodGenBench.ENABLED;
	}

	static final class Samplers {
		private final IdentityHashMap<DensityFunction, Bound> roots = new IdentityHashMap<>();
		private final Copier copier = new Copier(LOD);
		Bound get(DensityFunction function) {
			return roots.computeIfAbsent(function, f -> new Bound(enabled() ? f.mapAll(copier) : f));
		}
	}

	record Bound(DensityFunction function) {
		void sampleVolume(double[] out, DensityGrid grid) { function.fillArray(out, grid); }
		double[] sample(DensityGrid grid) {
			double[] out = new double[grid.size()];
			sampleVolume(out, grid);
			return out;
		}
		float sampleValue(int x, int y, int z) { return (float)function.compute(new DensityFunction.SinglePointContext(x, y, z)); }
	}

	static final class Copier implements DensityFunction.Visitor {
		private final HashMap<DensityFunction, DensityFunction> leaves = new HashMap<>();
		private final Mode mode;
		Copier(Mode mode) { this.mode = mode; }

		@Override public DensityFunction apply(DensityFunction f) {
			if (!(f instanceof BlendedNoise) && !(f instanceof DensityFunctions.Noise n && n.noise().noise() != null)) return f;
			return leaves.computeIfAbsent(f, leaf -> new Leaf(leaf, new LodNoiseKernels(leaf), mode));
		}
	}

	private record Leaf(DensityFunction original, LodNoiseKernels kernel, Mode mode) implements DensityFunction.SimpleFunction {
		@Override public double compute(FunctionContext c) {
			points.incrementAndGet();
			return switch (mode.backend) {
				case PLAIN -> original.compute(c);
				case JAVA, VECTOR -> kernel.point(c.blockX(), c.blockY(), c.blockZ());
				case NEON -> kernel.nativePoint(c.blockX(), c.blockY(), c.blockZ());
			};
		}

		@Override public void fillArray(double[] out, ContextProvider provider) {
			counted(out.length);
			Backend backend = mode.backend;
			if (backend == Backend.PLAIN) {
				original.fillArray(out, provider);
				return;
			}
			switch (backend) {
				case NEON -> kernel.nativeVolume(out, provider);
				case VECTOR -> LodNoiseVector.volume(kernel, out, provider);
				default -> provider.fillAllDirectly(out, this);
			}
			if (VERIFY > 0 && volumes.get() % VERIFY == 0 && provider instanceof DensityGrid) {
				double[] reference = new double[out.length];
				original.fillArray(reference, provider);
				verified.incrementAndGet();
				if (!java.util.Arrays.equals(out, reference)) {
					mismatches.incrementAndGet();
					throw new IllegalStateException("Noise parity failed for " + original.getClass().getName());
				}
			}
		}
		@Override public double minValue() { return original.minValue(); }
		@Override public double maxValue() { return original.maxValue(); }
		@Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return original.codec(); }
	}
}
