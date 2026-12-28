// SPDX-License-Identifier: Apache-2.0
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;

/**
 * Regression for the volumetric boundary on the December ocean route.
 * Camera 430.5 147.62 -530.5, yaw 110, pitch 24, FOV 70, time 12000.
 * Clear, 8 ordinary chunks, 64 DH chunks. Provide settled 1080p captures.
 * Baseline shafts on/off/on, then candidate on/off/on, return from 12
 * to 8, Native, Auto. Keep water reflections enabled.
 */
public final class SunsetCoastChecks {
	private static double brightness(BufferedImage image, int x, int y) {
		int rgb = image.getRGB(x, y);
		return ((rgb >> 16 & 255) + (rgb >> 8 & 255) + (rgb & 255)) / 3.0;
	}

	private record Step(double peak, double coherent, double localized) {}

	// The recorded coast pans change yaw only. Reproject the reference strip
	// rather than sampling a different patch of water on each frame.
	private record Pan(double sin, double cos) {
		private static final double FOCAL = 540 / Math.tan(Math.toRadians(35));
		private static final double DOWN = Math.sin(Math.toRadians(24));
		private static final double FORWARD = Math.cos(Math.toRadians(24));

		double sample(BufferedImage image, int x, int y) {
			if (sin == 0) return brightness(image, x, y);
			double right = x - 959.5, down = y - 539.5;
			double horizontal = FOCAL * FORWARD - down * DOWN;
			double vertical = FOCAL * DOWN + down * FORWARD;
			double turned = horizontal * cos + right * sin;
			double scale = FOCAL / (turned * FORWARD + vertical * DOWN);
			int u = (int) Math.round(959.5 + scale * (right * cos - horizontal * sin));
			int v = (int) Math.round(539.5 + scale * (vertical * FORWARD - turned * DOWN));
			return brightness(image, u, v);
		}
	}

	private static Step step(String file, double degrees) throws Exception {
		var image = ImageIO.read(new File(file));
		if (image == null || image.getWidth() != 1920 || image.getHeight() != 1080)
			throw new IllegalArgumentException("Expected a full HD capture");
		var pan = new Pan(Math.sin(Math.toRadians(degrees)), Math.cos(Math.toRadians(degrees)));
		// Straight section of the old near chunk edge, between the two shores.
		// Search both sides to catch small shifts from jitter or scale.
		double peak = 0, coherent = 0, localized = 0;
		for (int offset = -8; offset <= 8; offset++) {
			double delta = 0, edge = 0;
			double[] bands = new double[4];
			for (int x = 610; x < 778; x++) {
				int y = (int) Math.round(667 - 0.179 * (x - 600)) + offset;
				for (int dy = 2; dy <= 6; dy++) {
					double change = pan.sample(image, x, y - dy) - pan.sample(image, x, y + dy);
					// Subtract the mean slope of the two adjacent equal-width
					// intervals. A linear ramp cancels, a centred step remains.
					// Diagnostic only. Never use it to waive the raw limit.
					double span = pan.sample(image, x, y - 3 * dy) - pan.sample(image, x, y + 3 * dy);
					edge += change - (span - change) / 2;
					delta += change;
					bands[(x - 610) / 42] += change;
				}
			}
			peak = Math.max(peak, Math.abs(delta / (168 * 5)));
			localized = Math.max(localized, Math.abs(edge / (168 * 5)));
			// Distinguish a step along the chunk edge from a localized moving
			// reflection. Require the same sign in at least three quarters at
			// the same offset. This diagnostic never overrides the raw check.
			Arrays.sort(bands);
			coherent = Math.max(coherent, Math.max(bands[1], -bands[2]) / (42 * 5));
		}
		return new Step(peak, coherent, localized);
	}

	public static void main(String[] args) throws Exception {
		if (args.length == 8 && args[0].equals("--pan")) {
			double increment = Double.parseDouble(args[1]);
			if (!Double.isFinite(increment) || Math.abs(increment) > 1)
				throw new IllegalArgumentException("Expected a small yaw increment in degrees");
			boolean failed = false;
			for (int i = 0; i < 6; i++) {
				var sample = step(args[i + 2], i * increment);
				System.out.printf("%d yaw %.2f peak %.2f coherent %.2f localized %.2f%n",
						i, 110 + i * increment, sample.peak, sample.coherent, sample.localized);
				failed |= sample.peak > 6;
			}
			if (failed) throw new AssertionError("Raw sunset limit exceeded during pan");
			return;
		}
		if (args.length != 9) throw new IllegalArgumentException("Expected three reference and six candidate captures");
		double[] steps = new double[args.length];
		System.out.print("Peak/coherent/localized ");
		for (int i = 0; i < steps.length; i++) {
			Step sample = step(args[i], 0);
			steps[i] = sample.peak;
			System.out.printf("%.2f/%.2f/%.2f ", sample.peak, sample.coherent, sample.localized);
		}
		System.out.println();
		if (Math.min(steps[0], steps[2]) < 12 || steps[1] > 6)
			throw new AssertionError("Reference does not reproduce the shaft boundary");
		for (int i = 3; i < steps.length; i++)
			if (steps[i] > 6) throw new AssertionError("Sunset boundary in " + args[i]);
	}
}
