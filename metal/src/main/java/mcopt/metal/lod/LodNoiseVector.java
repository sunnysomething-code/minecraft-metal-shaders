package mcopt.metal.lod;

import jdk.incubator.vector.DoubleVector;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Java 17 Vector API control. Two double lanes per 128-bit register on Apple Silicon.
 * Permutation gathers use the mapped scalar implementation. Keep each octave's operation order. */
final class LodNoiseVector {
	private static DoubleVector sum(LodNoiseKernels.Octave[] stack, double x, double y, double z,
			double u, double v, double w, double smear) {
		DoubleVector total = DoubleVector.zero(DoubleVector.SPECIES_128);
		for (var o : stack) {
			DoubleVector samples = DoubleVector.zero(DoubleVector.SPECIES_128)
				.withLane(0, o.sample(x, y, z, smear)).withLane(1, o.sample(u, v, w, smear));
			total = total.add(samples.mul(o.amplitude()).mul(o.factor()));
		}
		return total;
	}

	static void volume(LodNoiseKernels k, double[] dest, DensityFunction.ContextProvider grid) {
		int i = 0;
		for (; i + 1 < dest.length; i += 2) {
			var a = grid.forIndex(i);
			double x = a.blockX() * k.sx, y = a.blockY() * k.sy, z = a.blockZ() * k.sx;
			var b = grid.forIndex(i + 1);
			double u = b.blockX() * k.sx, v = b.blockY() * k.sy, w = b.blockZ() * k.sx;
			double s = LodNoiseKernels.SECOND;
			if (!k.blended) {
				sum(k.stacks[0], x, y, z, u, v, w, 0).add(sum(k.stacks[1], x*s, y*s, z*s, u*s, v*s, w*s, 0))
					.mul(k.gain).intoArray(dest, i);
			} else {
				var t = sum(k.stacks[0], x/k.divisorX, y/k.divisorY, z/k.divisorX, u/k.divisorX, v/k.divisorY, w/k.divisorX,
					k.smear/k.divisorY).div(10).add(1).div(2);
				var low = sum(k.stacks[1], x, y, z, u, v, w, k.smear).div(512);
				var high = sum(k.stacks[2], x, y, z, u, v, w, k.smear).div(512);
				for (int j = 0; j < 2; j++)
					dest[i+j] = net.minecraft.util.Mth.clampedLerp(t.lane(j) >= 1 ? 0 : low.lane(j), t.lane(j) <= 0 ? 0 : high.lane(j), t.lane(j)) / 128;
			}
		}
		if (i < dest.length) {
			var a = grid.forIndex(i);
			dest[i] = k.point(a.blockX(), a.blockY(), a.blockZ());
		}
	}
}
