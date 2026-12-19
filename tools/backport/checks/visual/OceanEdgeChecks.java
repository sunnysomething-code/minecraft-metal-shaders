// SPDX-License-Identifier: Apache-2.0
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;

/**
 * Matched high ocean camera at 24.5,211.62,-88.5 facing 90,13 with 12 near chunks.
 * Supply a diagnostic frame with fully replaced near terrain marked red, a known
 * failing capture, and one or more candidate frames. Use the same pose, output
 * size, time, FOV and settings. Exclude shore, clouds and the temporal AA edge.
 */
public final class OceanEdgeChecks {
	private static double luma(BufferedImage image, int x, int y) {
		int c = image.getRGB(x, y);
		return .2126 * (c >> 16 & 255) + .7152 * (c >> 8 & 255) + .0722 * (c & 255);
	}

	private static double measure(BufferedImage mask, String path) throws Exception {
		var image = ImageIO.read(new File(path));
		int w = mask.getWidth(), h = mask.getHeight();
		if (image.getWidth() != w || image.getHeight() != h) throw new AssertionError("Mismatched sizes");
		double[] jumps = new double[w];
		int n = 0;
		for (int x = w / 6; x < w * 9 / 20; x++) {
			for (int y = h * 2 / 3; y < h - 10; y++) {
				int c = mask.getRGB(x, y);
				if ((c >> 16 & 255) < (c >> 8 & 255) + 80) continue;
				double gap = 0;
				for (int k = 3; k <= 6; k++)
					gap += luma(image, x, y + k) - luma(image, x, y - k);
				jumps[n++] = Math.abs(gap * .25);
				break;
			}
		}
		if (n < w / 5) throw new AssertionError("Insufficient boundary mask");
		Arrays.sort(jumps, 0, n);
		System.out.printf("%s: %d columns, median %.2f, p90 %.2f%n",
			new File(path).getName(), n, jumps[n / 2], jumps[n * 9 / 10]);
		return jumps[n / 2];
	}

	public static void main(String[] args) throws Exception {
		if (args.length < 3) throw new IllegalArgumentException("mask.png before.png after.png ...");
		var mask = ImageIO.read(new File(args[0]));
		double before = measure(mask, args[1]);
		if (before < 4) throw new AssertionError("Reference does not show a measurable seam");
		for (int i = 2; i < args.length; i++)
			if (measure(mask, args[i]) > before * .5) throw new AssertionError("Ocean depth boundary still visible");
	}
}
