// SPDX-License-Identifier: Apache-2.0
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Compare the same three-block concrete recess with Minecraft smooth lighting
 * on, off, on, off, on. Fixed exposure, no cloud shadows, time 4000.
 * At eye 640.5 211.62 -504.5 looking north, FOV 70, its back wall is
 * 9.5 blocks away, spanning x639..642 with two-block-deep side returns.
 */
public final class CornerLightChecks {
	private static double patch(BufferedImage image, int x) {
		double sum = 0;
		for (int y = 400; y < 580; y++) {
			for (int dx = 0; dx < 24; dx++) {
				int rgb = image.getRGB(x + dx, y);
				sum += ((rgb >> 16 & 255) + (rgb >> 8 & 255) + (rgb & 255)) / 3.0;
			}
		}
		return sum / (180 * 24);
	}

	private static double[] read(String file) throws Exception {
		var image = ImageIO.read(new File(file));
		if (image == null || image.getWidth() != 1920 || image.getHeight() != 1080)
			throw new IllegalArgumentException("Expected a full HD image");
		return new double[] {patch(image, 847), patch(image, 948), patch(image, 1049)};
	}

	public static void main(String[] args) throws Exception {
		if (args.length != 5) throw new IllegalArgumentException("Expected five settled captures");
		double[][] levels = new double[5][];
		for (int i = 0; i < args.length; i++) {
			levels[i] = read(args[i]);
			System.out.printf("left %.2f center %.2f right %.2f%n", levels[i][0], levels[i][1], levels[i][2]);
		}
		for (int i = 0; i < 5; i++) {
			for (int k = 0; k < 3; k++) {
				if (Math.abs(levels[i][k] - levels[i % 2][k]) > 3)
					throw new AssertionError("Unstable repeats");
			}
			if (i == 0) continue;
			double sign = i % 2 == 1 ? 1 : -1;
			double control = sign * (levels[i][1] - levels[i-1][1]);
			for (int k : new int[] {0, 2}) {
				double change = sign * (levels[i][k] - levels[i-1][k]);
				if (change < 5 || change - control < 5)
					throw new AssertionError("Corner shading did not change independently of center");
			}
		}
	}
}
