/*
 * Copyright 2026 mcopt-shade contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package mcopt.metal.mixin.shade;

import com.mojang.blaze3d.platform.Window;
import mcopt.metal.shade.ShadeOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import mcopt.metal.MetalBackend;
import mcopt.metal.shade.dims.ShadeXdr;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The output resolution (2026-10-09, Gael: "que todo se renderice a la resolución que se cambia", as on his 1080p monitor): the
 * window reports the chosen resolution as its framebuffer size (ShadeOutput.framebuffer), so the game's main target, the GUI
 * and the Metal surface's drawable all have that size, and the compositor stretches the layer over the window. Both ways the
 * size reaches the game: the query (startup, fullscreen changes, the surface's configuration) and the resize event.
 */
@Mixin(Window.class)
abstract class ShadeWindowMixin {
	@Shadow @Final private long window;

	@Redirect(method = "refreshFramebufferSize()V", at = @At(value = "INVOKE",
		target = "Lorg/lwjgl/glfw/GLFW;glfwGetFramebufferSize(J[I[I)V", remap = false))
	private void mcopt$outputSize(long handle, int[] width, int[] height) {
		GLFW.glfwGetFramebufferSize(handle, width, height);
		if (MetalBackend.owns(handle)) {
			ShadeXdr.configure(MetalBackend.layer());
			int[] output = ShadeOutput.framebuffer(width[0], height[0]);
			width[0] = output[0];
			height[0] = output[1];
		}
	}

	@Shadow private boolean vsync;
	@Shadow private int framebufferWidth;
	@Shadow private int framebufferHeight;
	@Shadow @Final private com.mojang.blaze3d.platform.WindowEventHandler eventHandler;

	@Inject(method = "onFramebufferResize(JII)V", at = @At("HEAD"), cancellable = true)
	private void mcopt$outputResize(long handle, int width, int height, CallbackInfo ci) {
		if (handle != window || !MetalBackend.owns(handle) || width <= 0 || height <= 0) return;
		int[] output = ShadeOutput.framebuffer(width, height);
		if (output[0] == width && output[1] == height) return;
		// GLFW's callback supplies physical pixels. Preserve vanilla's resize notification and its size-change test.
		if (framebufferWidth != output[0] || framebufferHeight != output[1]) {
			framebufferWidth = output[0];
			framebufferHeight = output[1];
			eventHandler.resizeDisplay();
		}
		MetalBackend.configure(framebufferWidth, framebufferHeight, vsync);
		ci.cancel();
	}
}
