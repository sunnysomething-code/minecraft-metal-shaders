// SPDX-License-Identifier: Apache-2.0
package probe;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/** Independent fallback for the isolated helper, including when the supervising process disappears. */
final class GuardPulse {
	private long checked, modified = Long.MIN_VALUE, lastChange;
	private boolean expired;

	boolean lost(Path root, String run) {
		if (expired) return true;
		long now = System.nanoTime();
		if (checked != 0 && now - checked < TimeUnit.SECONDS.toNanos(1)) return false;
		checked = now;
		Path file = root.resolve(run + ".pulse");
		if (!file.toString().equals(System.getenv("PROBE_GUARD"))) return expired = true;
		try {
			long stamp = Files.getLastModifiedTime(file).toMillis();
			if (stamp != modified) {
				modified = stamp;
				lastChange = now;
			}
		} catch (IOException missing) {
			return expired = true;
		}
		return expired = now - lastChange >= TimeUnit.SECONDS.toNanos(18);
	}
}
