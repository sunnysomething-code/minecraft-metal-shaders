// SPDX-License-Identifier: Apache-2.0
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;

/** Matched 1080p combined fixture at (24.5,102.62,-73.5), yaw 180 pitch 12.
 * Supply settled midnight frames with light off, on, on after reload and off again.
 * The central log patch avoids the silhouette as the bearing turns. */
public final class ContraptionLightChecks {
	private static double median(BufferedImage image, int x, int y, int w, int h) {
		double[] samples = new double[w * h];
		for (int i = 0; i < samples.length; i++) {
			int c = image.getRGB(x+i%w, y+i/w);
			samples[i] = .2126*(c>>16 & 255) + .7152*(c>>8 & 255) + .0722*(c & 255);
		}
		Arrays.sort(samples);
		return samples[samples.length / 2];
	}

	public static void main(String[] args) throws Exception {
		if (args.length != 4) throw new IllegalArgumentException("Expected off, on, reloaded, off");
		double dim = 0, bright = 255;
		for (int i = 0; i < args.length; i++) {
			var image = ImageIO.read(new File(args[i]));
			if (image.getWidth() != 1920 || image.getHeight() != 1080) throw new AssertionError("Wrong resolution");
			double log = median(image, 1350, 378, 52, 38);
			double lamp = median(image, 1336, 480, 24, 42);
			System.out.printf("%s log %.2f lantern %.2f%n", args[i], log, lamp);
			boolean on = i == 1 || i == 2;
			if (on != (lamp > 180)) throw new AssertionError("Unexpected lamp state or camera");
			if (on) bright = Math.min(bright, log);
			else dim = Math.max(dim, log);
		}
		if (bright < dim + 35) throw new AssertionError("Missing or stale contraption lighting");
	}
}
