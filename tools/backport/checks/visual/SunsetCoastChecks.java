// SPDX-License-Identifier: Apache-2.0
import java.awt.image.BufferedImage;
import java.io.File;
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

	private static double step(String file) throws Exception {
		var image = ImageIO.read(new File(file));
		if (image == null || image.getWidth() != 1920 || image.getHeight() != 1080)
			throw new IllegalArgumentException("Expected a full HD capture");
		// Straight section of the old near chunk edge, between the two shores.
		// Search both sides to catch small shifts from jitter or scale.
		double peak = 0;
		for (int offset = -8; offset <= 8; offset++) {
			double delta = 0;
			for (int x = 610; x < 778; x++) {
				int y = (int) Math.round(667 - 0.179 * (x - 600)) + offset;
				for (int dy = 2; dy <= 6; dy++)
					delta += brightness(image, x, y - dy) - brightness(image, x, y + dy);
			}
			peak = Math.max(peak, Math.abs(delta / (168 * 5)));
		}
		return peak;
	}

	public static void main(String[] args) throws Exception {
		if (args.length != 9) throw new IllegalArgumentException("Expected three reference and six candidate captures");
		double[] steps = new double[args.length];
		for (int i = 0; i < steps.length; i++) steps[i] = step(args[i]);
		for (double value : steps) System.out.printf("%.2f ", value);
		System.out.println();
		if (Math.min(steps[0], steps[2]) < 12 || steps[1] > 6)
			throw new AssertionError("Reference does not reproduce the shaft boundary");
		for (int i = 3; i < steps.length; i++)
			if (steps[i] > 6) throw new AssertionError("Sunset boundary in " + args[i]);
	}
}
