// SPDX-License-Identifier: Apache-2.0
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import jdk.jfr.consumer.*;

/**
 * Correlate a diagnostic JFR with LifecycleProbe's wall clock. Report samples
 * in windows containing a long inter-present gap. Samples include normal work
 * around the gap. Native and Java samples have independent sampling periods.
 */
public final class LifecycleProfile {
	private static final Pattern WINDOW = Pattern.compile("PROBE lifecycle wall=(\\d+) .*? maxMs=([.0-9]+)");
	private final Map<String, Long> java = new HashMap<>(), nativeCalls = new HashMap<>(),
		allocations = new HashMap<>(), waits = new HashMap<>(), paths = new HashMap<>();
	private long gcMs;
	private double maxMs;

	private static String name(RecordedFrame frame) {
		var method = frame.getMethod();
		return method.getType().getName() + "." + method.getName();
	}

	private void record(RecordedEvent event) {
		String type = event.getEventType().getName();
		if (type.equals("jdk.GarbageCollection")) {
			gcMs += event.getDuration("sumOfPauses").toMillis();
			return;
		}
		if (event.getStackTrace() == null || event.getStackTrace().getFrames().isEmpty()) return;
		var thread = event.hasField("sampledThread") ? event.getThread("sampledThread") : event.getThread();
		if (thread == null || !"Render thread".equals(thread.getJavaName())) return;
		var stack = event.getStackTrace().getFrames();
		var leaf = name(stack.get(0));
		String owner = stack.stream().map(LifecycleProfile::name)
			.filter(n -> !n.startsWith("java.") && !n.startsWith("jdk.") && !n.startsWith("sun."))
			.findFirst().orElse(leaf);
		switch (type) {
			case "jdk.ExecutionSample" -> {
				java.merge(leaf, 1L, Long::sum);
				paths.merge(owner, 1L, Long::sum);
			}
			case "jdk.NativeMethodSample" -> nativeCalls.merge(leaf, 1L, Long::sum);
			case "jdk.ObjectAllocationSample" -> allocations.merge(owner, event.getLong("weight"), Long::sum);
			case "jdk.ThreadPark", "jdk.JavaMonitorEnter" -> waits.merge(owner, event.getDuration().toMillis(), Long::sum);
		}
	}

	private static void top(String label, Map<String, Long> map) {
		if (map.isEmpty()) return;
		System.out.print(label);
		map.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed())
			.limit(5).forEach(e -> System.out.print(" " + e.getKey() + "=" + e.getValue()));
		System.out.println();
	}

	private void print() {
		System.out.printf("GC pause sum %d ms%n", gcMs);
		top("Java samples", java);
		top("First non-JDK frame", paths);
		top("Native samples", nativeCalls);
		top("Monitor/park ms", waits);
		top("Allocation weight bytes", allocations);
	}

	public static void main(String[] args) throws Exception {
		if (args.length != 2) throw new IllegalArgumentException("probe.log recording.jfr");
		var windows = new TreeMap<Long, LifecycleProfile>();
		try (var lines = Files.lines(Path.of(args[0]))) {
			lines.forEach(line -> {
				var match = WINDOW.matcher(line);
				if (!match.find()) return;
				var w = new LifecycleProfile();
				w.maxMs = Double.parseDouble(match.group(2));
				windows.put(Long.parseLong(match.group(1)), w);
			});
		}
		var total = new LifecycleProfile();
		var baselined = new HashSet<Long>();
		try (var events = new RecordingFile(Path.of(args[1]))) {
			while (events.hasMoreEvents()) {
				var event = events.readEvent();
				// A late recording can attribute bytes allocated before JFR started
				// to a thread's first sampled object. Discard that baseline weight.
				if ("jdk.ObjectAllocationSample".equals(event.getEventType().getName())
						&& baselined.add(event.getThread().getJavaThreadId())) continue;
				total.record(event);
				var entry = windows.ceilingEntry(event.getEndTime().toEpochMilli());
				if (entry != null) entry.getValue().record(event);
			}
		}
		windows.forEach((end, w) -> {
			if (w.maxMs < 1000 || (w.java.isEmpty() && w.nativeCalls.isEmpty() && w.waits.isEmpty())) return;
			System.out.printf("Window ending %d max %.2f ms%n", end, w.maxMs);
			w.print();
		});
		System.out.println("Recording total");
		total.print();
	}
}
