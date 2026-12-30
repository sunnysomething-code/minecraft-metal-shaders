// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import mcopt.metal.FrameWait;
import mcopt.metal.MetalBackend;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderSystem.class)
abstract class FramerateLimiterMixin {
	@Shadow private static double lastDrawTime;

	@Inject(method = "limitDisplayFPS(I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$preciseWait(int fps, CallbackInfo ci) {
		if (!MetalBackend.active() || !FrameWait.ENABLED || fps <= 0) return;
		double now = GLFW.glfwGetTime();
		double period = 1.0 / fps;
		double target = lastDrawTime + period;
		if (FrameWait.alreadyPaced(fps)) {
			GLFW.glfwPollEvents();
			lastDrawTime = GLFW.glfwGetTime();
		} else if (FrameWait.skipForVsync(fps)) {
			lastDrawTime = now;
		} else {
			// Long waits (e.g. a background window) must service GLFW events as in the 1.20.1 limiter.
			while (target - now > 0.010) {
				GLFW.glfwWaitEventsTimeout(target - now - 0.005);
				now = GLFW.glfwGetTime();
			}
			if (target > now) FrameWait.sleep((long)((target - now) * 1_000_000_000.0));
			GLFW.glfwPollEvents();
			now = GLFW.glfwGetTime();
			lastDrawTime = FrameWait.VSYNC_LIMITER && now >= target && now - target < period ? target : now;
			FrameWait.onLimiterEnd(System.nanoTime());
		}
		ci.cancel();
	}
}
