// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.shade.dims;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Reconstruct the upstream End sky flash from the world clock on clients predating EndFlashState. */
final class EndSkyFlash {
	private long period = Long.MIN_VALUE;
	private int offset, duration;
	float xAngle, yAngle;

	float intensity(long tick, float partial) {
		updatePeriod((tick - 1) / 600);
		float previous = at((tick - 1) % 600);
		updatePeriod(tick / 600);
		return Mth.lerp(partial, previous, at(tick % 600));
	}
	private void updatePeriod(long next) {
		if (period == next) return;
		period = next;
		if (next == 0) { duration = 0; offset = 0; xAngle = yAngle = 0; return; }
		RandomSource rng = RandomSource.create(next);
		rng.nextFloat();
		offset = rng.nextInt(201);
		duration = 100 + rng.nextInt(Math.min(380, 600 - offset) - 99);
		xAngle = Mth.lerp(rng.nextFloat(), -60f, 10f);
		yAngle = Mth.lerp(rng.nextFloat(), -180f, 180f);
	}
	private float at(long tick) {
		return duration != 0 && tick >= offset && tick <= offset + duration ? Mth.sin((tick - offset) * (float)Math.PI / duration) : 0f;
	}
}
