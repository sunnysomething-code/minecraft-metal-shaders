// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import com.mojang.blaze3d.platform.GlDebug;
import mcopt.metal.MetalBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlDebug.class)
abstract class GlDebugMixin {
	@Inject(method = "enableDebugCallback", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glDebug(CallbackInfo callback) {
		// GLFW_NO_API has no GL callbacks. Metal validation is controlled by the Metal runtime.
		if (MetalBackend.active()) callback.cancel();
	}
}
