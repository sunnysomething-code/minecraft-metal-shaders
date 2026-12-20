// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.moepus.createbetterfps.renderer.SodiumByteBuffer", remap = false)
abstract class CreateBufferMixin {
	@Shadow @Final private static Long2IntMap WORLD_LIGHT_CACHE;
	@Shadow private boolean useLevelLight;

	/** Match Catnip's per-batch lifetime. A block position alone is not a cache
	 * key across light updates, virtual worlds, dimensions or reconnects. */
	@Inject(method = "defaultRenderInto(Lnet/minecraft/class_4587;Lnet/minecraft/class_4588;)V",
		at = @At("HEAD"), require = 1, allow = 1)
	private void mcopt$refreshWorldLight(CallbackInfo ci) {
		if (useLevelLight) WORLD_LIGHT_CACHE.clear();
	}
}
