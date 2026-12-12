// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.lod;

import java.util.Arrays;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/** Headless comparison with the mapped game's noise functions. No level or client. */
public final class NoiseChecks {
	private static int checked;
	private static void same(double expected, double actual, String path, int index) {
		if (Double.doubleToRawLongBits(expected) != Double.doubleToRawLongBits(actual))
			throw new AssertionError(path + " at " + index + " expected " + expected + " got " + actual);
		checked++;
	}

	private static void compare(DensityFunction f, DensityGrid grid) {
		double[] reference = new double[grid.size()], out = new double[reference.length];
		f.fillArray(reference, grid);
		var irregular = new DensityFunction.ContextProvider() {
			public DensityFunction.FunctionContext forIndex(int i) { return grid.forIndex(reference.length - 1 - i); }
			public void fillAllDirectly(double[] values, DensityFunction func) {
				for (int i = 0; i < values.length; i++) values[i] = func.compute(forIndex(i));
			}
		};
		var mode = new LodNativeNoise.Mode(LodNativeNoise.Backend.JAVA);
		DensityFunction wrapped = f.mapAll(new LodNativeNoise.Copier(mode));
		if (wrapped == f) throw new AssertionError("Unwrapped noise");
		for (var backend : LodNativeNoise.Backend.values()) {
			mode.backend = backend;
			Arrays.fill(out, Double.NaN);
			wrapped.fillArray(out, grid);
			for (int i = 0; i < out.length; i++) same(reference[i], out[i], backend.name(), i);
			wrapped.fillArray(out, irregular);
			for (int i = 0; i < out.length; i++) same(reference[out.length - 1 - i], out[i], backend.name(), i);
			for (int i = 0; i < out.length; i += 13) same(reference[i], wrapped.compute(grid.forIndex(i)), backend.name(), i);
		}
	}

	public static void main(String[] args) {
		net.minecraft.SharedConstants.tryDetectVersion();
		net.minecraft.server.Bootstrap.bootStrap();
		for (long seed : new long[]{1L, -73191L, 0x55555555aaaaaaaal}) {
			var random = RandomSource.create(seed);
			var normal = NormalNoise.create(random, -6, 1, 0, 0.7, 1, 0.25);
			var holder = new DensityFunction.NoiseHolder(Holder.direct(normal.parameters()), normal);
			var blend = new BlendedNoise(random, 0.25, 0.125, 80, 160, 8);
			for (var grid : new DensityGrid[]{new DensityGrid(11, 49, 9, -23, -64, -16, 4, 8, 4),
					new DensityGrid(5, 8, 6, -29999000, -1000, 29999000, 32, 128, 16)}) {
				compare(blend, grid);
				compare(new DensityFunctions.Noise(holder, 0.75, 0.5), grid);
				compare(new DensityFunctions.Noise(holder, 1, 0), grid);
			}
		}
		System.out.println("Verified " + checked + " bitwise 1.20.1 density comparisons across Java, Vector, NEON and plain paths");
	}
}
