// SPDX-License-Identifier: Apache-2.0
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import java.util.Locale;
import javax.imageio.ImageIO;

/** Factory 20.5 102.62 -76.5 yaw -146 pitch 20. Settled rain, Auto, fixed exposure.
 * Supply the initial 100%, 0%, 250%, 100%, 0% and 100% captures in that order.
 * Three disjoint floor patches avoid the rotating gears and the moving sky.
 */
public final class WetFilmChecks {
	private static double trimmed(BufferedImage image, int[] patch) {
		int[] sum = new int[(patch[2] - patch[0]) * (patch[3] - patch[1])];
		int i = 0;
		for (int y = patch[1]; y < patch[3]; y++) for (int x = patch[0]; x < patch[2]; x++) {
			int pixel = image.getRGB(x, y);
			sum[i++] = (pixel & 255) + (pixel >> 8 & 255) + (pixel >> 16 & 255);
		}
		Arrays.sort(sum);
		// Remove both tails to limit the influence of bright and dark rain particles.
		return Arrays.stream(sum, i / 5, i - i / 5).average().orElseThrow() / 3;
	}

	public static void main(String[] args) throws Exception {
		if (args.length != 6) throw new IllegalArgumentException("Expected six rain captures");
		int[][] patches = {{1420, 768, 1760, 947}, {90, 623, 362, 828}, {706, 911, 1153, 1031}};
		double[][] values = new double[patches.length][args.length];
		for (int frame = 0; frame < args.length; frame++) {
			var image = ImageIO.read(new File(args[frame]));
			if (image == null || image.getWidth() != 1920 || image.getHeight() != 1080)
				throw new IllegalArgumentException("Expected 1080p captures");
			for (int p = 0; p < patches.length; p++) values[p][frame] = trimmed(image, patches[p]);
		}
		for (double[] v : values) {
			double low = Math.min(v[0], Math.min(v[3], v[5]));
			double high = Math.max(v[0], Math.max(v[3], v[5]));
			double repeat = Math.max(high - low, Math.abs(v[1] - v[4]));
			double signal = Math.min(Math.min(v[1], v[4]) - high, low - v[2]);
			System.out.printf(Locale.ROOT, "Minimum step %.2f, repeat spread %.2f%n", signal, repeat);
			if (signal <= Math.max(1, 2 * repeat)) throw new AssertionError("Indistinct or reversed wet-film response");
		}
	}
}
