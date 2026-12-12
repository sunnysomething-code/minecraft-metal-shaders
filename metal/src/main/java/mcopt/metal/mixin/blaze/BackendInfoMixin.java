// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import com.mojang.blaze3d.systems.RenderSystem;
import mcopt.metal.MetalBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderSystem.class)
abstract class BackendInfoMixin {
	// Proxy textures require GL. Match the limits enforced by both BlazeTexture and MetalAttachments.
	@Inject(method = "maxSupportedTextureSize()I", at = @At("HEAD"), cancellable = true)
	private static void mcopt$textureLimit(CallbackInfoReturnable<Integer> result) {
		if (MetalBackend.active()) result.setReturnValue(16384);
	}

	@Inject(method = {"getApiDescription", "getCapsString"}, at = @At("HEAD"), cancellable = true)
	private static void mcopt$api(CallbackInfoReturnable<String> result) {
		if (MetalBackend.active()) result.setReturnValue("Metal / " + MetalBackend.deviceName());
	}
}
