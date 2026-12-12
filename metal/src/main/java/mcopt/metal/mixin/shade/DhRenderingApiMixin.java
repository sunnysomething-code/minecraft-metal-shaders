// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.shade;

import com.seibel.distanthorizons.api.enums.config.EDhApiRenderingApi;
import com.seibel.distanthorizons.common.wrappers.minecraft.MinecraftRenderWrapper;
import mcopt.metal.mixin.blaze.LightTextureAccess;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.common.wrappers.minecraft.MinecraftRenderWrapper", remap = false)
abstract class DhRenderingApiMixin {
	@Inject(method = "getMcRenderingApi", at = @At("HEAD"), cancellable = true)
	private void mcopt$metal(CallbackInfoReturnable<EDhApiRenderingApi> ci) {
		// The pinned API distinguishes OpenGL, Vulkan and other renderers.
		ci.setReturnValue(EDhApiRenderingApi.UNKNOWN);
	}

	@Inject(method = "updateLightmap", at = @At("HEAD"), cancellable = true)
	private void mcopt$lightmap(CallbackInfo ci) {
		// DH's wrapper must exist per dimension for RenderParam. Borrow the Blaze3D name
		// of the uploaded native image instead of repeating the upload through raw GL.
		var light = (LightTextureAccess)Minecraft.getInstance().gameRenderer.lightTexture();
		((MinecraftRenderWrapper)(Object)this).setLightmapId(light.mcopt$image().getId());
		ci.cancel();
	}
}
