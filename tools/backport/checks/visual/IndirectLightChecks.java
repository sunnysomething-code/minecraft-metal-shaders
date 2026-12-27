// SPDX-License-Identifier: Apache-2.0
import java.io.File;
import javax.imageio.ImageIO;

/** Fixed exposure, no cloud shadows for the daylight comparison.
 * Camera 640.5 211.62 -504.5 facing north, vertical FOV 70, time 4000.
 * Measure a shaded diorite column, then enclose the same scene with stone.
 * Arguments in order (percent):
 *   daylight bounce 100 0 400 0, early lighting 0 400, improved 100
 *   sealed cave light 100 0 600 0 100
 */
public final class IndirectLightChecks {
	private record Sample(double red, double green, double blue) {
		double change(Sample other) {
			return Math.max(Math.abs(red - other.red),
				Math.max(Math.abs(green - other.green), Math.abs(blue - other.blue)));
		}
	}

	private static Sample read(String path) throws Exception {
		var image = ImageIO.read(new File(path));
		if (image == null || image.getWidth() != 1920 || image.getHeight() != 1080)
			throw new IllegalArgumentException("Expected full HD " + path);
		long r = 0, g = 0, b = 0;
		for (int y = 418; y < 482; y++) {
			for (int x = 513; x < 577; x++) {
				int c = image.getRGB(x, y);
				r += c >> 16 & 255;
				g += c >> 8 & 255;
				b += c & 255;
			}
		}
		return new Sample(r / 4096., g / 4096., b / 4096.);
	}

	public static void main(String[] args) throws Exception {
		if (args.length != 12) throw new IllegalArgumentException("Expected seven daylight and five sealed captures");
		Sample[] s = new Sample[12];
		for (int i = 0; i < s.length; i++) s[i] = read(args[i]);
		double drift = Math.max(Math.max(s[0].change(s[6]), s[1].change(s[3])),
			Math.max(s[7].change(s[11]), s[8].change(s[10])));
		double warm = s[2].red - s[1].red;
		double cool = s[9].blue - s[8].blue;
		double control = s[4].change(s[5]);
		System.out.printf("Bounce red +%.2f, cave blue +%.2f, repeat drift %.2f, early lighting delta %.2f%n",
			warm, cool, drift, control);
		if (drift > 3 || control > 2) throw new AssertionError("Unstable or ineffective control");
		if (warm < 6 || warm <= s[2].blue - s[1].blue || s[0].red <= s[1].red || s[0].red >= s[2].red)
			throw new AssertionError("Expected warm bounce in shadow");
		if (cool < 12 || cool <= s[9].red - s[8].red || s[7].blue <= s[8].blue || s[7].blue >= s[9].blue)
			throw new AssertionError("Expected cool cave minimum");
	}
}
