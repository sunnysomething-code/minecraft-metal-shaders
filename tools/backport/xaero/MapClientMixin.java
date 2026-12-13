// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.maps.mixin;

import mcopt.compat.maps.MapCalls;
import mcopt.metal.compat.maps.MapShutdown;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.class_310", remap = false)
abstract class MapClientMixin {
	@Redirect(method = "method_1519()V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/class_1132;method_3747(Z)V"), require = 1)
	private void mcopt$halt(@Coerce MinecraftServer server, boolean wait) {
		var cache = MapCalls.shapes();
		MapShutdown.halt(server, wait, cache == null ? null : cache::supplyForIOThread);
	}
}
