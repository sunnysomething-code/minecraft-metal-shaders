// SPDX-License-Identifier: Apache-2.0
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.TreeMap;
import jdk.jfr.consumer.*;

/** Stream a closed client's JFR. Times are epoch milliseconds, end exclusive.
 * Allocation weights estimate traffic, never retained or committed bytes. */
public final class ReloadProfile {
	private record Heap(long id, long used, long committed) {}

	private static String site(RecordedFrame frame) {
		var m = frame.getMethod();
		return m.getType().getName() + "." + m.getName();
	}

	public static void main(String[] args) throws Exception {
		if (args.length != 3) throw new IllegalArgumentException("recording.jfr start_ms end_ms");
		long start = Long.parseLong(args[1]), end = Long.parseLong(args[2]);
		if (end <= start) throw new IllegalArgumentException("Empty interval");
		var seen = new HashSet<Long>();
		var heap = new TreeMap<java.time.Instant, Heap>();
		var sites = new HashMap<String, Long>();
		long weight = 0, count = 0, readerBytes = 0, readerSamples = 0;
		try (var file = new RecordingFile(Path.of(args[0]))) {
			while (file.hasMoreEvents()) {
				var e = file.readEvent();
				long t = e.getStartTime().toEpochMilli();
				switch (e.getEventType().getName()) {
					case "jdk.GCHeapSummary" -> {
						if (t >= end || !"After GC".equals(e.getString("when"))) continue;
						RecordedObject space = e.getValue("heapSpace");
						heap.put(e.getStartTime(), new Heap(e.getLong("gcId"), e.getLong("heapUsed") >> 20,
								space.getLong("committedSize") >> 20));
					}
					case "jdk.ObjectAllocationSample" -> {
						// Baseline each thread over the recording, including the lead-in.
						var thread = e.getThread();
						if (thread == null || seen.add(thread.getJavaThreadId()) || t < start || t >= end) continue;
						long bytes = e.getLong("weight");
						weight += bytes;
						count++;
						var stack = e.getStackTrace();
						// Count each sample once even if a provider delegates to another
						// resource. The first non-JDK frame changes with reader wrappers.
						if (stack != null && stack.getFrames().stream().map(ReloadProfile::site)
								.anyMatch("net.minecraft.class_3298.method_43039"::equals)) {
							readerBytes += bytes;
							readerSamples++;
						}
						String owner = stack == null ? "(no stack)" : stack.getFrames().stream()
								.map(ReloadProfile::site).filter(s -> !(s.startsWith("java.") || s.startsWith("sun.")
										|| s.startsWith("jdk."))).findFirst().orElse("(JDK)");
						sites.merge(owner, bytes, Long::sum);
					}
				}
			}
		}
		var from = java.time.Instant.ofEpochMilli(start);
		var window = heap.tailMap(from, true);
		if (window.isEmpty() || count == 0) throw new IllegalStateException("Missing allocation or post-GC events");
		System.out.println("Before window " + heap.lowerEntry(from));
		long committed = -1;
		for (var sample : window.entrySet()) {
			var value = sample.getValue();
			if (value.committed != committed) System.out.println(sample);
			committed = value.committed;
		}
		System.out.println("Last in window " + window.lastEntry());
		System.out.printf("%d post-GC samples, %d allocation samples, %d MiB estimated traffic%n",
				window.size(), count, weight >> 20);
		System.out.printf("Resource.openAsReader inclusive subset: %d samples, %d MiB%n",
				readerSamples, readerBytes >> 20);
		sites.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(10)
				.forEach(e -> System.out.printf("%d MiB %s%n", e.getValue() >> 20, e.getKey()));
	}
}
