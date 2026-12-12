// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.lod;

import net.minecraft.world.level.levelgen.DensityFunction;

/** A strided, Y-major grid over vanilla's double-precision density tree. */
record DensityGrid(int nx, int ny, int nz, int x0, int y0, int z0, int dx, int dy, int dz)
		implements DensityFunction.ContextProvider {
	int size() { return Math.multiplyExact(nx, Math.multiplyExact(ny, nz)); }

	@Override public DensityFunction.SinglePointContext forIndex(int index) {
		int col = index / ny;
		return new DensityFunction.SinglePointContext(x0 + col % nx * dx, y0 + index % ny * dy, z0 + col / nx * dz);
	}

	@Override public void fillAllDirectly(double[] out, DensityFunction f) {
		if (out.length != size()) throw new IllegalArgumentException("Density grid length");
		for (int i = 0; i < out.length; i++) out[i] = f.compute(forIndex(i));
	}
}
