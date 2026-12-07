// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import mcopt.metal.MetalBackend;
import mcopt.metal.blaze.MetalTargetAccess;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Minecraft.class)
abstract class PresentMixin {
	@Redirect(method = "runTick(Z)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;blitToScreen(II)V"))
	private void mcopt$finalBlit(RenderTarget target, int width, int height) {
		if (!MetalBackend.active()) {
			target.blitToScreen(width, height);
			return;
		}
		// Mirror RenderTarget.blitToScreen's queue boundary. Entity outlines and other offscreen blits have their own destinations.
		var access = (MetalTargetAccess)target;
		if (RenderSystem.isInInitPhase()) MetalBackend.present(access.mcopt$target().attachments);
		else RenderSystem.recordRenderCall(() -> MetalBackend.present(access.mcopt$target().attachments));
	}
}
