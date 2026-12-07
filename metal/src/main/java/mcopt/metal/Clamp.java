// SPDX-License-Identifier: Apache-2.0
package mcopt.metal;

/** Java 17 equivalents of the JDK clamp overloads used by mcopt. Preserve signed zero and NaN semantics. */
public final class Clamp {
	private Clamp() {}

	public static int clamp(long value, int min, int max) {
		if (min > max) throw new IllegalArgumentException("Reversed clamp bounds");
		return (int)Math.min(Math.max(value, min), max);
	}

	public static long clamp(long value, long min, long max) {
		if (min > max) throw new IllegalArgumentException("Reversed clamp bounds");
		return Math.min(Math.max(value, min), max);
	}

	public static float clamp(float value, float min, float max) {
		if (Float.isNaN(min) || Float.isNaN(max) || Float.compare(min, max) > 0)
			throw new IllegalArgumentException("Invalid clamp bounds");
		return Math.min(Math.max(value, min), max);
	}

	public static double clamp(double value, double min, double max) {
		if (Double.isNaN(min) || Double.isNaN(max) || Double.compare(min, max) > 0)
			throw new IllegalArgumentException("Invalid clamp bounds");
		return Math.min(Math.max(value, min), max);
	}
}
