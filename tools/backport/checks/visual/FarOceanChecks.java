// SPDX-License-Identifier: Apache-2.0
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;

/**
 * Camera 24.5,211.62,-88.5 facing 90,13. Match FOV, time and DH radius.
 * Mark 0 < LOD alpha < 1 magenta in a diagnostic frame to locate the far
 * ocean strip independently of its brightness. Compare the strongest local
 * downward step and the dip below both neighbours in each column. This doesn't measure LOD extent.
 */
public final class FarOceanChecks {
	private static BufferedImage read(String path) throws Exception {
		var image = ImageIO.read(new File(path));
		if (image.getWidth() != 1920 || image.getHeight() != 1080)
			throw new IllegalArgumentException("Expected a full HD capture");
		return image;
	}

	private static double luma(BufferedImage image, int x, int y) {
		double sum = 0;
		for (int k = -3; k <= 3; k++) {
			int c = image.getRGB(x + k, y);
			sum += .2126 * (c >> 16 & 255) + .7152 * (c >> 8 & 255) + .0722 * (c & 255);
		}
		return sum / 7;
	}

	private static double measure(BufferedImage mask, String path, boolean track) throws Exception {
		var image = read(path);
		double[] steps = new double[410];
		double[] dips = new double[steps.length];
		int n = 0;
		for (int x = 430; x < 840; x++) {
			int centre = 0, best = 40;
			for (int y = 480; y <= 610; y++) {
				int c = mask.getRGB(x, y);
				int magenta = Math.min(c >> 16 & 255, c & 255) - (c >> 8 & 255);
				if (magenta > best) {
					best = magenta;
					centre = y;
				}
			}
			if (centre == 0) continue;
			// The original alpha strip can fall entirely in the sky after a change
			// in coverage. Include both locations and every row in between.
			int water = track ? OceanRadiusChecks.waterRow(image, x) : centre;
			if (water < 0 || luma(image, x, water - 16) - luma(image, x, water + 16) < 8) continue;
			int first = track ? Math.min(centre - 6, water - 12) : centre - 6;
			int last = track ? Math.max(centre + 6, water + 12) : centre + 6;
			for (int y = first; y <= last; y++) {
				steps[n] = Math.max(steps[n], luma(image, x, y - 3) - luma(image, x, y + 3));
				double base = Math.min(luma(image, x, y - 4), luma(image, x, y + 4));
				dips[n] = Math.max(dips[n], base - luma(image, x, y));
			}
			n++;
		}
		if (n < 300) throw new AssertionError("Insufficient matching ocean columns " + n);
		Arrays.sort(steps, 0, n);
		Arrays.sort(dips, 0, n);
		System.out.printf("%s %d columns, step median %.2f, p90 %.2f, dip median %.2f, p90 %.2f%n",
			new File(path).getName(), n, steps[n / 2], steps[n * 9 / 10], dips[n / 2], dips[n * 9 / 10]);
		return dips[n / 2];
	}

	public static void main(String[] args) throws Exception {
		boolean track = args.length > 0 && args[0].equals("--track");
		int start = track ? 1 : 0;
		if (args.length < start + 3) throw new IllegalArgumentException("[--track] mask.png before.png after.png ...");
		var mask = read(args[start]);
		double before = measure(mask, args[start + 1], track);
		for (int i = start + 2; i < args.length; i++)
			if (measure(mask, args[i], track) >= before * .5) throw new AssertionError("Far strip regression");
	}
}
