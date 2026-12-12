package mcopt.metal.lod;

import java.lang.ref.Reference;
import java.nio.ByteBuffer;
import mcopt.metal.bindings.MetalCalls;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.*;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryUtil;

/** Immutable octave parameters for one wired 1.20.1 noise leaf. The direct buffer owns all native data. */
final class LodNoiseKernels {
	static final double SECOND = 1.0181268882175227;
	final double sx, sy, divisorX, divisorY, smear, gain;
	final Octave[][] stacks;
	final boolean blended;
	private final ByteBuffer data;

	record Octave(ImprovedNoise noise, double frequency, double amplitude, double factor) {
		@SuppressWarnings("deprecation")
		double sample(double x, double y, double z, double smear) {
			return noise.noise(PerlinNoise.wrap(x * frequency), PerlinNoise.wrap(y * frequency),
				PerlinNoise.wrap(z * frequency), smear * frequency, y * frequency);
		}
	}

	private static Octave[] octaves(PerlinNoise noise, boolean blend) {
		var levels = noise.noiseLevels;
		var out = new java.util.ArrayList<Octave>();
		double frequency = blend ? 1 : noise.lowestFreqInputFactor;
		double factor = blend ? 1 : noise.lowestFreqValueFactor;
		for (int i = 0; i < levels.length; i++) {
			ImprovedNoise n = blend ? noise.getOctaveNoise(i) : levels[i];
			if (n != null) out.add(new Octave(n, frequency, blend ? 1 : noise.amplitudes.getDouble(i), factor));
			frequency *= blend ? 0.5 : 2;
			factor *= blend ? 2 : 0.5;
		}
		return out.toArray(Octave[]::new);
	}

	LodNoiseKernels(DensityFunction leaf) {
		if (leaf instanceof BlendedNoise b) {
			blended = true;
			sx = b.xzMultiplier;
			sy = b.yMultiplier;
			divisorX = b.xzFactor;
			divisorY = b.yFactor;
			smear = sy * b.smearScaleMultiplier;
			gain = 1;
			stacks = new Octave[][]{octaves(b.mainNoise, true), octaves(b.minLimitNoise, true), octaves(b.maxLimitNoise, true)};
		} else {
			var n = (DensityFunctions.Noise)leaf;
			var normal = java.util.Objects.requireNonNull(n.noise().noise());
			blended = false;
			sx = n.xzScale();
			sy = n.yScale();
			divisorX = divisorY = 1;
			smear = 0;
			gain = normal.valueFactor;
			stacks = new Octave[][]{octaves(normal.first, false), octaves(normal.second, false), new Octave[0]};
		}
		int count = stacks[0].length + stacks[1].length + stacks[2].length;
		data = BufferUtils.createByteBuffer(Math.addExact(64, Math.multiplyExact(count, 304)));
		data.putDouble(sx).putDouble(sy).putDouble(divisorX).putDouble(divisorY).putDouble(smear).putDouble(gain);
		data.putInt(blended ? 1 : 0);
		for (var stack : stacks) data.putInt(stack.length);
		for (var stack : stacks) for (var layer : stack) {
			var n = layer.noise;
			if (n.p.length != 256) throw new IllegalArgumentException("Invalid noise permutation");
			data.putDouble(n.xo).putDouble(n.yo).putDouble(n.zo);
			data.putDouble(layer.frequency).putDouble(layer.amplitude).putDouble(layer.factor).put(n.p);
		}
		data.flip();
	}

	private double sum(int index, double x, double y, double z, double smear) {
		double value = 0;
		for (Octave o : stacks[index]) value += o.amplitude * o.sample(x, y, z, smear) * o.factor;
		return value;
	}

	double point(int bx, int by, int bz) {
		double x = bx * sx, y = by * sy, z = bz * sx;
		if (!blended) return (sum(0, x, y, z, 0) + sum(1, x * SECOND, y * SECOND, z * SECOND, 0)) * gain;
		double t = (sum(0, x / divisorX, y / divisorY, z / divisorX, smear / divisorY) / 10 + 1) / 2;
		double low = t >= 1 ? 0 : sum(1, x, y, z, smear);
		double high = t <= 0 ? 0 : sum(2, x, y, z, smear);
		return Mth.clampedLerp(low / 512, high / 512, t) / 128;
	}

	double nativePoint(int x, int y, int z) {
		try { return MetalCalls.mcn_density_point(MemoryUtil.memAddress(data), x, y, z); }
		finally { Reference.reachabilityFence(data); }
	}

	private static final ThreadLocal<ByteBuffer> WORK = new ThreadLocal<>();

	void nativeVolume(double[] out, DensityFunction.ContextProvider provider) {
		int count = out.length;
		if (count == 0) return;
		int bytes = Math.multiplyExact(count, provider instanceof DensityGrid ? 8 : 20);
		var work = WORK.get();
		if (work == null || work.capacity() < bytes) {
			work = BufferUtils.createByteBuffer(bytes);
			WORK.set(work);
		}
		long dest = MemoryUtil.memAddress(work);
		try {
			if (provider instanceof DensityGrid g) {
				if (g.size() != count) throw new IllegalArgumentException("Noise grid length");
				MetalCalls.mcn_density_grid(MemoryUtil.memAddress(data), dest, g.nx(), g.ny(), g.nz(),
					g.x0(), g.y0(), g.z0(), g.dx(), g.dy(), g.dz());
			} else {
				long positions = dest + 8L * count;
				for (int i = 0; i < count; i++) {
					var c = provider.forIndex(i);
					long a = positions + 12L * i;
					MemoryUtil.memPutInt(a, c.blockX());
					MemoryUtil.memPutInt(a + 4, c.blockY());
					MemoryUtil.memPutInt(a + 8, c.blockZ());
				}
				MetalCalls.mcn_density_array(MemoryUtil.memAddress(data), dest, positions, count);
			}
			work.asDoubleBuffer().get(out);
		} finally {
			Reference.reachabilityFence(work);
			Reference.reachabilityFence(data);
		}
	}
}
