// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud;

import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import java.io.*;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.Executors;
import java.util.zip.ZipFile;

/** Compare the adapter's scoped model path with Resource.openAsReader on Java 17. */
public final class ModelBufferChecks {
	private static int defaults;

	private static BufferedReader open(InputStream input, boolean model) {
		var reader = new InputStreamReader(input, StandardCharsets.UTF_8);
		if (model) return ModelReadBuffer.open(reader, args ->
				ModelReadBuffer.wrap((Reader) args[0], unexpected -> { throw new AssertionError(); }));
		return ModelReadBuffer.wrap(reader, args -> {
			defaults++;
			return new BufferedReader((Reader) args[0]);
		});
	}

	private static String decode(byte[] bytes, boolean model) throws Exception {
		try (var reader = open(new ByteArrayInputStream(bytes), model)) {
			StringWriter out = new StringWriter();
			reader.transferTo(out);
			return out.toString();
		}
	}

	private static long scan(ZipFile zip, boolean model) throws Exception {
		var buffer = new char[1024];
		long chars = 0;
		var entries = zip.entries();
		while (entries.hasMoreElements()) {
			var entry = entries.nextElement();
			var name = entry.getName();
			if (!name.endsWith(".json") || !(name.contains("/models/") || name.contains("/blockstates/"))) continue;
			try (var reader = open(zip.getInputStream(entry), model)) {
				int n;
				while ((n = reader.read(buffer)) >= 0) chars += n;
			}
		}
		return chars;
	}

	public static void main(String[] args) throws Exception {
		var pool = Executors.newSingleThreadExecutor();
		try {
			ModelReadBuffer.open(null, unused -> {
				try {
					if (!pool.submit(() -> decode(new byte[]{65}, false)).get().equals("A") || defaults != 1)
						throw new AssertionError();
				} catch (Exception e) { throw new AssertionError(e); }
				return ModelReadBuffer.open(null, nested -> { throw new IllegalArgumentException("open"); });
			});
			throw new AssertionError("open failure swallowed");
		} catch (IllegalArgumentException expected) {
			if (!"open".equals(expected.getMessage())) throw expected;
		} finally {
			pool.shutdown();
		}
		if (!decode(new byte[0], false).isEmpty() || defaults != 2) throw new AssertionError("scope leaked");
		for (int size : new int[]{0, 510, 511, 512, 513, 1023, 8191, 8192, 65536}) {
			String value = "x".repeat(size) + "雪🚂";
			byte[] json = ("{\"name\":\"" + value + "\"}").getBytes(StandardCharsets.UTF_8);
			if (!decode(json, false).equals(decode(json, true))) throw new AssertionError("UTF-8");
			var input = new ByteArrayInputStream(json) {
				int closes;
				@Override public void close() { closes++; }
			};
			try (var reader = open(input, true)) {
				reader.mark(100000);
				reader.readLine();
				reader.reset();
				if (!JsonParser.parseReader(reader).getAsJsonObject().get("name").getAsString().equals(value))
					throw new AssertionError("JSON");
			}
			if (input.closes != 1) throw new AssertionError("close");
			var truncated = Arrays.copyOf(json, json.length - 4);
			if (!decode(truncated, false).equals(decode(truncated, true))) throw new AssertionError("truncated UTF-8");
			try (var reader = open(new ByteArrayInputStream(truncated), true)) {
				JsonParser.parseReader(reader);
				throw new AssertionError("accepted malformed input");
			} catch (JsonSyntaxException expected) {}
		}
		System.out.println("Model reader scope, UTF-8, mark, malformed input and close checks passed");
		var bean = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
		long id = Thread.currentThread().getId();
		for (String file : args) try (var zip = new ZipFile(file)) {
			long n = scan(zip, false);
			if (n == 0 || scan(zip, true) != n) throw new AssertionError("empty or incomplete scan");
			long[] bytes = new long[2];
			for (int pass : new int[]{0, 1, 1, 0}) {
				long start = bean.getThreadAllocatedBytes(id);
				if (scan(zip, pass == 1) != n) throw new AssertionError("length");
				bytes[pass] += bean.getThreadAllocatedBytes(id) - start;
			}
			System.out.printf("%d chars/scan, allocated bytes/scan %d → %d%n", n, bytes[0] / 2, bytes[1] / 2);
		}
	}
}
