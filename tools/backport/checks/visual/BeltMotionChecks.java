// SPDX-License-Identifier: Apache-2.0
import java.io.File;
import javax.imageio.ImageIO;

/** Three settled daylight or lantern-lit images per pass, 800 ms apart, at the seven-segment
 * belt fixture, camera (24.5,102.62,-70.5), yaw 180 pitch 18, 1920x1080. */
public final class BeltMotionChecks {
	public static void main(String[] args) throws Exception {
		if (args.length == 0 || args.length % 3 != 0) throw new IllegalArgumentException("Expected frame triples");
		double previous = 0;
		for (int i = 0; i < args.length; i++) {
			var image = ImageIO.read(new File(args[i]));
			if (image.getWidth() != 1920 || image.getHeight() != 1080) throw new AssertionError("Resolution");
			int samples = 0;
			long sum = 0;
			for (int y = 519; y < 581; y++) for (int x = 580; x < 1030; x++) {
				int c = image.getRGB(x,y), r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
				if (r > 125 && g > 100 && g > b * 2 && r > b * 2) {
					samples++;
					sum += x;
				}
			}
			if (samples < 200) throw new AssertionError("No transported gold in " + args[i]);
			double center = (double)sum / samples;
			System.out.printf("%s centre %.1f, pixels %d%n", args[i], center, samples);
			if (i % 3 != 0 && (previous - center < 50 || previous - center > 145))
				throw new AssertionError("Unexpected item displacement in " + args[i]);
			previous = center;
		}
	}
}
