// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import mcopt.metal.MetalBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureUtil.class)
abstract class TextureUtilMixin {
	@Inject(method = "prepareImage(Lcom/mojang/blaze3d/platform/NativeImage$InternalGlFormat;IIII)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$prepare(NativeImage.InternalGlFormat format, int id, int lastMip, int w, int h, CallbackInfo ci) {
		if (!MetalBackend.active()) return;
		RenderSystem.assertOnRenderThreadOrInit();
		GlStateManager._bindTexture(id);
		if (lastMip >= 0) MetalBackend.targets().currentImage().allocate(format.glFormat(), w, h, lastMip);
		ci.cancel();
	}
}
