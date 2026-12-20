// SPDX-License-Identifier: Apache-2.0
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Front view of the ice workshop in the combined save, 640 132 -518 180 0.
 * Supply the unlit control then one or more settled, locally lit frame triples.
 * The visible teeth must move relative to the background in every train.
 * Use integrated server Speed readings separately to verify the actual RPM.
 */
public final class WorkshopChecks {
	private static BufferedImage read(String file) throws Exception {
		var image = ImageIO.read(new File(file));
		if (image.getWidth() != 1920 || image.getHeight() != 1080) throw new AssertionError("Resolution");
		return image;
	}

	private static int red(BufferedImage image, int x, int y) {
		return image.getRGB(x, y) >> 16 & 255;
	}

	private static double difference(BufferedImage a, BufferedImage b, int cx, int cy) {
		double total = 0;
		for (int y = cy - 48; y < cy + 48; y++)
			for (int x = cx - 64; x < cx + 64; x++)
				total += Math.abs(red(a, x, y) - red(b, x, y));
		return total / (128 * 96);
	}

	private static void check(BufferedImage dark, String[] files, int start) throws Exception {
		var a = read(files[start]);
		var b = read(files[start + 1]);
		var c = read(files[start + 2]);
		double motion = 255, light = 255;
		// The lamp at the right occludes the outer gears in the upper row.
		for (int x : new int[] {155, 715, 1290, 1570}) {
			for (int y : new int[] {210, 464, 716}) {
				light = Math.min(light, difference(dark, a, x, y));
				motion = Math.min(motion, Math.max(difference(a, b, x, y), difference(b, c, x, y)));
			}
		}
		double still = Math.max(difference(a, b, 960, 445), difference(b, c, 960, 445));
		System.out.printf("%s, 12 trains, min relight %.2f, min motion %.2f, stationary wall %.2f%n",
			new File(files[start]).getName(), light, motion, still);
		if (light < 20 || motion < 3 || motion < 2 * still) throw new AssertionError("Workshop regression");
	}

	public static void main(String[] args) throws Exception {
		if (args.length < 4 || args.length % 3 != 1) throw new IllegalArgumentException("unlit.png [a.png b.png c.png] ...");
		var dark = read(args[0]);
		for (int i = 1; i < args.length; i += 3) check(dark, args, i);
	}
}
