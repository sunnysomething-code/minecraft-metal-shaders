// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cached fake players have no normal disconnect to unregister advancement
 * listeners. Fabric 0.6.6 uses weak values but strongly keys them by level. */
@Mixin(value = FakePlayer.class, remap = false)
abstract class FakePlayerLifecycleMixin {
	@Shadow @Final private static Map<?, FakePlayer> FAKE_PLAYER_MAP;

	// Railways conductors subclass FakePlayer directly and never enter the
	// Fabric cache. Neither this index nor its values may keep a world alive.
	@Unique private static final Map<MinecraftServer, Set<PlayerAdvancements>> mcopt$trackers = new WeakHashMap<>();

	@Inject(method = "<init>", at = @At("RETURN"))
	private void mcopt$trackUncachedPlayer(CallbackInfo ci) {
		FakePlayer player = (FakePlayer) (Object) this;
		if (player.getClass() == FakePlayer.class) return;
		synchronized (mcopt$trackers) {
			mcopt$trackers.computeIfAbsent(player.server, ignored -> Collections.newSetFromMap(new WeakHashMap<>()))
				.add(player.getAdvancements());
		}
	}

	@Inject(method = "<clinit>()V", at = @At("TAIL"))
	private static void mcopt$onLoad(CallbackInfo ci) {
		ServerLifecycleEvents.SERVER_STOPPED.register(FakePlayerLifecycleMixin::mcopt$releaseStopped);
	}

	@Unique
	private static void mcopt$releaseStopped(MinecraftServer server) {
		// On the stopped server thread, after the last save. Leave any other
		// server's profiles, triggers and cached players entirely untouched.
		Set<PlayerAdvancements> trackers;
		synchronized (mcopt$trackers) {
			trackers = mcopt$trackers.remove(server);
		}
		if (trackers != null) {
			for (PlayerAdvancements tracker : trackers) tracker.stopListening();
		}
		var entries = FAKE_PLAYER_MAP.entrySet().iterator();
		while (entries.hasNext()) {
			var player = entries.next().getValue();
			if (player.server != server) continue;
			player.getAdvancements().stopListening();
			entries.remove();
		}
	}
}
