// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import mcopt.metal.FrameWait;
import mcopt.metal.MetalBackend;
import mcopt.metal.bindings.MetalCalls;
import mcopt.metal.blaze.MetalTargetAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class PresentMixin {
	@Inject(method = "runTick(Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;turnPlayer()V"))
	private void mcopt$afterTick(boolean tick, CallbackInfo ci) {
		if (!MetalBackend.active()) return;
		var mc = (Minecraft)(Object)this;
		FrameWait.afterTick(mc.level != null && mc.screen == null && mc.getOverlay() == null && !mc.options.enableVsync().get()
			? mc.getWindow().getFramerateLimit() : 0);
	}

	// Cocoa's outer event pool can outlive the whole Java game loop. In particular,
	// Metal API validation autoreleases temporary objects on individual draw calls.
	// Keep this scope local to rendering, before GLFW polls events or the frame is presented.
	@WrapOperation(method = "runTick(Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;render(FJZ)V"))
	private void mcopt$renderFrame(GameRenderer renderer, float partialTick, long nanos, boolean tick, Operation<Void> original) {
		long pool = MetalBackend.active() ? MetalCalls.mc_blaze_frame_pool() : 0;
		try {
			original.call(renderer, partialTick, nanos, tick);
		} finally {
			if (pool != 0) MetalCalls.mc_blaze_drain_frame_pool(pool);
		}
	}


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
