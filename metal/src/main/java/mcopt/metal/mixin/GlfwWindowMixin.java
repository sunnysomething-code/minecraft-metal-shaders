// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin;

import com.mojang.blaze3d.platform.Window;
import mcopt.metal.MetalBackend;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GLCapabilities;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
abstract class GlfwWindowMixin {
	@Shadow @Final private long window;
	@Shadow private boolean vsync;
	@Shadow public abstract int getWidth();
	@Shadow public abstract int getHeight();

	@Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwCreateWindow(IILjava/lang/CharSequence;JJ)J", remap = false))
	private long mcopt$create(int width, int height, CharSequence title, long monitor, long share) {
		if (MetalBackend.enabled()) GLFW.glfwWindowHint(GLFW.GLFW_CLIENT_API, GLFW.GLFW_NO_API);
		return GLFW.glfwCreateWindow(width, height, title, monitor, share);
	}

	@Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwMakeContextCurrent(J)V", remap = false))
	private void mcopt$openDevice(long handle) {
		if (!MetalBackend.enabled()) {
			GLFW.glfwMakeContextCurrent(handle);
			return;
		}
		try {
			MetalBackend.open(handle);
		} catch (RuntimeException | Error failure) {
			if (handle != 0) GLFW.glfwDestroyWindow(handle);
			throw failure;
		}
	}

	@Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL;createCapabilities()Lorg/lwjgl/opengl/GLCapabilities;", remap = false))
	private GLCapabilities mcopt$configureOutput() {
		if (!MetalBackend.owns(window)) return GL.createCapabilities();
		// 1.20.1 discards this result. GLFW_NO_API has no GL context or capabilities table.
		return null;
	}

	@Inject(method = {"refreshFramebufferSize()V", "onFramebufferResize(JII)V"}, at = @At("RETURN"))
	private void mcopt$resize(CallbackInfo ci) {
		if (MetalBackend.owns(window)) MetalBackend.configure(getWidth(), getHeight(), vsync);
	}

	@Redirect(method = "updateVsync(Z)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwSwapInterval(I)V", remap = false))
	private void mcopt$configureVsync(int interval) {
		if (MetalBackend.owns(window)) MetalBackend.configure(getWidth(), getHeight(), interval != 0);
		else GLFW.glfwSwapInterval(interval);
	}

	@Inject(method = "close()V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwDestroyWindow(J)V", remap = false))
	private void mcopt$detach(CallbackInfo ci) {
		if (MetalBackend.owns(window)) MetalBackend.close();
	}
}
