// SPDX-License-Identifier: Apache-2.0
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;

/**
 * Locate the visible sea boundary in the open left part of the matched daytime
 * 24.5,211.62,-88.5 view (yaw 90, pitch 13, vertical FOV 70). Intersect those
 * screen rays with sea level. The measured radius should be similar across
 * headings. This checks the shape and extent of the fade, not its dark rim.
 */
public final class OceanRadiusChecks {
	private static final double PITCH = Math.toRadians(13), FOCAL = 540 / Math.tan(Math.toRadians(35));

	private static double blue(BufferedImage image, int x, int y) {
		int sum = 0;
		for (int dx = -3; dx <= 3; dx++) {
			int rgb = image.getRGB(x + dx, y);
			sum += (rgb & 255) - (rgb >> 16 & 255);
		}
		return sum / 7.;
	}

	// First sustained transition from warm haze to blue water in the matched camera.
	static int waterRow(BufferedImage image, int x) {
		for (int y = 461; y < 810; y++) {
			if (blue(image, x, y) >= 15 && blue(image, x, y + 6) >= 25) return y;
		}
		return -1;
	}

	private static double radius(int x, double y) {
		double down = (y + .5 - 540) / FOCAL;
		double depth = (211.62 - 63) / (Math.sin(PITCH) + down * Math.cos(PITCH));
		return depth * Math.hypot((x + .5 - 960) / FOCAL, Math.cos(PITCH) - down * Math.sin(PITCH));
	}

	private static double measure(String path, int chunks) throws Exception {
		var image = ImageIO.read(new File(path));
		if (image.getWidth() != 1920 || image.getHeight() != 1080)
			throw new IllegalArgumentException("Expected full HD");
		double[] radii = new double[760];
		int n = 0;
		for (int x = 60; x < 820; x++) {
			if (blue(image, x, 460) >= 0) continue;
			int y = waterRow(image, x);
			if (y < 0) continue;
			double a = blue(image, x, y - 1), b = blue(image, x, y);
			if (a < 15) radii[n++] = radius(x, y - (b - 15) / (b - a)) / (16 * chunks);
		}
		if (n < 720) throw new AssertionError("Insufficient haze and water columns " + n);
		Arrays.sort(radii, 0, n);
		double spread = radii[9 * n / 10] - radii[n / 10];
		System.out.printf("%s %d columns, radius fraction p10 %.3f p50 %.3f p90 %.3f, spread %.3f%n",
			new File(path).getName(), n, radii[n / 10], radii[n / 2], radii[9 * n / 10], spread);
		if (radii[n / 10] < .85) throw new AssertionError("Premature fade");
		return spread;
	}

	public static void main(String[] args) throws Exception {
		if (args.length < 2) throw new IllegalArgumentException("32|64 control.png [candidates...]");
		int chunks = Integer.parseInt(args[0]);
		if (chunks != 32 && chunks != 64) throw new IllegalArgumentException("Uncalibrated distance");
		double control = measure(args[1], chunks);
		for (int i = 2; i < args.length; i++)
			if (measure(args[i], chunks) > control * .5) throw new AssertionError("Angular variation remains");
	}
}
