// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.shade;

import java.lang.ref.WeakReference;
import net.minecraft.client.multiplayer.ClientLevel;

/** Render-thread history marker. A disabled pass may never see the next
 * level, so its identity check must not own the previous level's chunks.
 * Only a change of level allocates. */
public final class LevelIdentity {
	private WeakReference<ClientLevel> previous = new WeakReference<>(null);

	public boolean changed(ClientLevel level) {
		if (previous.refersTo(level)) return false;
		previous = new WeakReference<>(level);
		return true;
	}

	public void clear() { previous.clear(); }
	public boolean present() { return !previous.refersTo(null); }
}
