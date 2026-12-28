// SPDX-License-Identifier: Apache-2.0
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;

/**
 * Isolated labPBR material check. A metallic center and a zero-F0 border
 * share the same albedo and light. Alpha 255 is the no-emission sentinel.
 * No normal map. A 7x6 polished andesite wall at 60 130 -60, eye at
 * 63.5 132.62 -52.5, yaw 180, pitch 0, 70 degrees configured FOV
 * in spectator flight (77 degrees effective, 104.44 px per block).
 * Fixed exposure, no cloud shadows. Supply settled 1080p shots in order
 * with specular strength 100, 0, 100, 0, 100. Repeat with PBR off as
 * a negative control (--disabled). Do not ship this pack.
 */
public final class SpecularChecks {
	private static void fixture(Path output) throws Exception {
		var map = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < 16; y++)
			for (int x = 0; x < 16; x++)
				map.setRGB(x, y, x >= 4 && x < 12 && y >= 4 && y < 12 ? 0xffe6e600 : 0xffe60000);
		try (var zip = new ZipOutputStream(Files.newOutputStream(output, StandardOpenOption.CREATE_NEW))) {
			zip.putNextEntry(new ZipEntry("pack.mcmeta"));
			zip.write("{\"pack\":{\"pack_format\":15,\"description\":\"Metal isolated F0 check\"}}".getBytes(StandardCharsets.UTF_8));
			zip.putNextEntry(new ZipEntry("assets/minecraft/textures/block/polished_andesite_s.png"));
			if (!ImageIO.write(map, "png", zip)) throw new IllegalStateException("PNG writer unavailable");
		}
	}

	private static double[] regions(String path) throws Exception {
		var img = ImageIO.read(Path.of(path).toFile());
		if (img == null || img.getWidth() != 1920 || img.getHeight() != 1080)
			throw new IllegalArgumentException("Expected 1920x1080");
		double stride = 540 / Math.tan(Math.toRadians(77 * .5)) / 6.5;
		// Average equal-area windows over 20 blocks. Keep well away from
		// texture boundaries and the silhouette of the wall.
		double[] result = new double[20 * 2 * 3];
		int i = 0;
		for (int y = -1; y <= 2; y++)
			for (int x = -2; x <= 2; x++) {
				int cx = (int)Math.round(960 + x * stride);
				int cy = (int)Math.round(540 + (.12 - y) * stride);
				for (int dx : new int[]{0, (int)Math.round(.375 * stride)})
					for (int shift : new int[]{0, 8, 16}) {
						int sum = 0;
						for (int v = -7; v <= 7; v++)
							for (int u = -7; u <= 7; u++)
								sum += img.getRGB(cx + dx + u, cy + v) >> shift & 255;
						result[i++] = sum / 225.0;
					}
			}
		return result;
	}

	private static double delta(double[] a, double[] b, int offset) {
		double sum = 0;
		for (int i = offset; i < a.length; i += 6)
			for (int channel = 0; channel < 3; channel++)
				sum += Math.abs(a[i+channel] - b[i+channel]);
		return sum / (a.length / 2);
	}

	public static void main(String[] args) throws Exception {
		if (args.length == 2 && args[0].equals("--fixture")) {
			fixture(Path.of(args[1]));
			return;
		}
		boolean disabled = args.length == 6 && args[0].equals("--disabled");
		if (!disabled && args.length != 5) throw new IllegalArgumentException("Expected on/off/on/off/on");
		double[][] s = new double[5][];
		for (int i = 0; i < s.length; i++) s[i] = regions(args[i + (disabled ? 1 : 0)]);
		double signal = Double.MAX_VALUE, peak = 0, noise = 0;
		for (int i = 1; i < s.length; i++) {
			double center = delta(s[i], s[i-1], 0), border = delta(s[i], s[i-1], 3);
			System.out.printf("Toggle %d, center %.2f, border %.2f%n", i, center, border);
			signal = Math.min(signal, center);
			peak = Math.max(peak, center);
			noise = Math.max(noise, border);
			if (i > 1) noise = Math.max(noise, delta(s[i], s[i-2], 0));
		}
		System.out.printf("Minimum response %.2f, max control drift %.2f%n", signal, noise);
		if (disabled) {
			if (Math.max(peak, noise) >= 4) throw new AssertionError("Disabled PBR control was unstable");
		} else if (signal < 8 || signal < 3 * noise) {
			throw new AssertionError("No isolated specular response");
		}
	}
}
