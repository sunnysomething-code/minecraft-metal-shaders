// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import mcopt.metal.MetalBackend;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(RenderSystem.class)
abstract class FlipFrameMixin {
	// The surrounding event polling, queued render calls and tessellator cleanup still run in their vanilla order.
	@Redirect(method = "flipFrame(J)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwSwapBuffers(J)V", remap = false))
	private static void mcopt$swap(long window) {
		if (MetalBackend.owns(window)) MetalBackend.swap();
		else GLFW.glfwSwapBuffers(window);
	}
}
