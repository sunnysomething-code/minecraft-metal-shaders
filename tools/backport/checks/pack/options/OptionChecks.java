// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.shade;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Properties;
import mcopt.metal.Profile;
import mcopt.metal.shade.weather.ShadeWeather;

/** Run only in a disposable scratch directory, with the remapped renderer as the sole dependency. */
public final class OptionChecks {
	private static void checkFilm(ByteBuffer uniform, float expected) {
		ShadeWeather.pack(uniform);
		float actual = uniform.getFloat(ShadeLook.WATER_ABS);
		if (!Float.isFinite(actual) || Math.abs(actual - expected) > 1e-6f)
			throw new AssertionError("Wet film exponent " + actual + " expected " + expected);
	}

	public static void main(String[] args) throws Exception {
		if (!Files.isRegularFile(Path.of(".option-test"))) throw new IllegalStateException("Use check_options.py");
		Profile.apply();
		int tier = Integer.parseInt(args[0]);
		if (tier != Shade.TIER) throw new AssertionError("Wrong preset " + Shade.PRESET);
		var options = ShadeOptions.all();
		var uniform = ByteBuffer.allocate(4096).order(ByteOrder.LITTLE_ENDIAN);
		var expected = new Properties();
		var seen = new HashSet<String>();
		int positions = 0;
		if (options.size() != 167 || ShadeOptions.PAGES.size() != 12)
			throw new AssertionError("Unexpected base catalogue " + options.size() + " / " + ShadeOptions.PAGES.size());
		if (Files.exists(Path.of("expected"))) {
			try (var reader = Files.newBufferedReader(Path.of("expected"))) { expected.load(reader); }
			for (var o : options) {
				int pos = Integer.parseInt(expected.getProperty(o.key));
				if (o.pos() != pos) throw new AssertionError(o.key + " reopened " + o.pos() + " expected " + pos);
			}
			if (expected.size() != options.size()) throw new AssertionError("Changed option count");
		}
		if (args[1].equals("verify")) {
			// The shader still consumes hand-authored values literally.
			System.setProperty("mcopt.shade.wetDark", "0.002");
			checkFilm(uniform, 0.002f);
			for (var o : options) if (o != ShadeOptions.PRESET) o.reset();
			checkFilm(uniform, 0.2f);
			ShadeSettings.save(Path.of("."));
			var file = new Properties();
			try (var reader = Files.newBufferedReader(Path.of("config/mcopt.properties"))) { file.load(reader); }
			for (var o : options) if (o != ShadeOptions.PRESET && file.containsKey(o.key))
				throw new AssertionError("Reset kept " + o.key);
			if (!"none".equals(file.getProperty("profile"))) throw new AssertionError("Profile lost");
			return;
		}
		for (var o : options) {
			if (!seen.add(o.key)) throw new AssertionError("Duplicate key " + o.key);
			o.reset();
			if (o.pos() != o.defaultPos()) throw new AssertionError(o.key + " reset");
			for (int i = o.min; i <= o.max; i++) {
				o.set(i);
				if (o.pos() != i) throw new AssertionError(o.key + " position " + i + " became " + o.pos());
				if (o.key.equals("mcopt.shade.wetDark")) checkFilm(uniform, i * 0.002f);
				positions++;
			}
			int next = o == ShadeOptions.PRESET ? (tier + 1) % 4 : o.defaultPos() == o.min ? o.max : o.min;
			o.set(next);
			expected.setProperty(o.key, Integer.toString(next));
		}
		ShadeSettings.save(Path.of("."));
		try (var writer = Files.newBufferedWriter(Path.of("expected"))) { expected.store(writer, null); }
		System.out.println("Checked " + Shade.PRESET + " " + options.size() + " options, " + positions + " positions");
	}
}
