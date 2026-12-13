// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.compat.maps;

import net.minecraft.server.MinecraftServer;

/** Client emergency save only. The integrated server unloads Xaero's world data under
 * a lock that a tile reader can hold while awaiting a render-thread shape query. */
public final class MapShutdown {
	private MapShutdown() {}

	public static void halt(MinecraftServer server, boolean wait, Runnable shapes) {
		if (!wait || shapes == null) {
			server.halt(wait);
			return;
		}
		Thread thread = server.getRunningThread();
		server.halt(false);
		boolean interrupted = false;
		try {
			while (thread.isAlive()) {
				// Run only the map's existing shape supplier. Do not pump general game tasks during a crash.
				shapes.run();
				try { thread.join(2); }
				catch (InterruptedException e) { interrupted = true; }
			}
		} finally {
			if (interrupted) Thread.currentThread().interrupt();
		}
	}
}
