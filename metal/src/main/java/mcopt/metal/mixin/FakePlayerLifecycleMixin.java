// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin;

import java.util.Map;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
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

	@Inject(method = "<clinit>()V", at = @At("TAIL"))
	private static void mcopt$onLoad(CallbackInfo ci) {
		ServerLifecycleEvents.SERVER_STOPPED.register(FakePlayerLifecycleMixin::mcopt$releaseStopped);
	}

	@Unique
	private static void mcopt$releaseStopped(MinecraftServer server) {
		// On the stopped server thread, after the last save. Leave any other
		// server's profiles, triggers and cached players entirely untouched.
		var entries = FAKE_PLAYER_MAP.entrySet().iterator();
		while (entries.hasNext()) {
			var player = entries.next().getValue();
			if (player.server != server) continue;
			player.getAdvancements().stopListening();
			entries.remove();
		}
	}
}
