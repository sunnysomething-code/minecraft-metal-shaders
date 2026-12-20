// SPDX-License-Identifier: Apache-2.0
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;

/**
 * Stained glass and stone over smooth quartz at time 2500. Use settled
 * 1920x1080 images from 50.5,137.62,-79.5 facing 180,90. See run 103.
 */
public final class ShadowChecks {
	private static double channel(BufferedImage image, int x, int y, int shift) {
		double sum = 0;
		for (int j = -15; j <= 15; j++)
			for (int i = -15; i <= 15; i++) sum += image.getRGB(x + i, y + j) >> shift & 255;
		return sum / (31 * 31);
	}

	private static double measure(String file, boolean tint) throws Exception {
		var image = ImageIO.read(new File(file));
		if (image.getWidth() != 1920 || image.getHeight() != 1080) throw new AssertionError("Resolution");
		double[] excess = new double[3];
		for (int k = 0; k < 3; k++) {
			int y = 155 + 193 * k;
			double[] rgb = {channel(image, 890, y, 16), channel(image, 890, y, 8), channel(image, 890, y, 0)};
			excess[k] = rgb[k] - Math.max(rgb[(k + 1) % 3], rgb[(k + 2) % 3]);
		}

		// Use the green channel across the left shadow edge. Normalize by
		// local lit and shaded references to allow exposure to adapt.
		double lit = channel(image, 780, 730, 8), dark = channel(image, 890, 730, 8);
		if (lit - dark < 45) throw new AssertionError("Missing stone shadow in " + file);
		int[] widths = new int[51];
		for (int i = 0; i < widths.length; i++) {
			for (int x = 805; x <= 855; x++) {
				double t = ((image.getRGB(x, 700 + i) >> 8 & 255) - dark) / (lit - dark);
				if (t >= .1 && t <= .9) widths[i]++;
			}
		}
		Arrays.sort(widths);
		int width = widths[widths.length / 2];
		System.out.printf("%s channel excess %.1f %.1f %.1f, stone %.1f, lit %.1f, edge %d px%n",
			new File(file).getName(), excess[0], excess[1], excess[2], dark, lit, width);
		for (double value : excess)
			if (tint ? value < 20 : Math.abs(value) > 15) throw new AssertionError("Tint in " + file);
		return width;
	}

	public static void main(String[] args) throws Exception {
		if (args.length != 5) throw new IllegalArgumentException("on tintOff restored softOff restored");
		double first = measure(args[0], true);
		measure(args[1], false);
		double middle = measure(args[2], true);
		double hard = measure(args[3], true);
		double last = measure(args[4], true);
		if (Math.min(first, Math.min(middle, last)) <= hard) throw new AssertionError("PCSS edge");
	}
}
