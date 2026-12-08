// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import com.mojang.blaze3d.platform.GlStateManager;
import mcopt.metal.MetalBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import org.lwjgl.system.MemoryStack;

@Mixin(GlStateManager.class)
public abstract class UniformStateMixin {

	@Inject(method = "_glUniform1i(II)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glUniform1i(int location, int value, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		if (location != -1) {
			try (var stack = MemoryStack.stackPush()) { MetalBackend.programs().active().integers(location, 1, stack.ints(value)); }
		}
		callback.cancel();
	}

	@Inject(method = "_glUniform1(ILjava/nio/IntBuffer;)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glUniform1Ii(int location, IntBuffer data, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		if (location != -1) MetalBackend.programs().active().integers(location, 1, data);
		callback.cancel();
	}

	@Inject(method = "_glUniform1(ILjava/nio/FloatBuffer;)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glUniform1If(int location, FloatBuffer data, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		if (location != -1) MetalBackend.programs().active().floats(location, 1, 1, false, data);
		callback.cancel();
	}

	@Inject(method = "_glUniform2(ILjava/nio/IntBuffer;)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glUniform2Ii(int location, IntBuffer data, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		if (location != -1) MetalBackend.programs().active().integers(location, 2, data);
		callback.cancel();
	}

	@Inject(method = "_glUniform2(ILjava/nio/FloatBuffer;)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glUniform2If(int location, FloatBuffer data, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		if (location != -1) MetalBackend.programs().active().floats(location, 2, 1, false, data);
		callback.cancel();
	}

	@Inject(method = "_glUniformMatrix2(IZLjava/nio/FloatBuffer;)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glUniformMatrix2(int location, boolean transpose, FloatBuffer data, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		if (location != -1) MetalBackend.programs().active().floats(location, 2, 2, transpose, data);
		callback.cancel();
	}

	@Inject(method = "_glUniform3(ILjava/nio/IntBuffer;)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glUniform3Ii(int location, IntBuffer data, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		if (location != -1) MetalBackend.programs().active().integers(location, 3, data);
		callback.cancel();
	}

	@Inject(method = "_glUniform3(ILjava/nio/FloatBuffer;)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glUniform3If(int location, FloatBuffer data, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		if (location != -1) MetalBackend.programs().active().floats(location, 3, 1, false, data);
		callback.cancel();
	}

	@Inject(method = "_glUniformMatrix3(IZLjava/nio/FloatBuffer;)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glUniformMatrix3(int location, boolean transpose, FloatBuffer data, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		if (location != -1) MetalBackend.programs().active().floats(location, 3, 3, transpose, data);
		callback.cancel();
	}

	@Inject(method = "_glUniform4(ILjava/nio/IntBuffer;)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glUniform4Ii(int location, IntBuffer data, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		if (location != -1) MetalBackend.programs().active().integers(location, 4, data);
		callback.cancel();
	}

	@Inject(method = "_glUniform4(ILjava/nio/FloatBuffer;)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glUniform4If(int location, FloatBuffer data, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		if (location != -1) MetalBackend.programs().active().floats(location, 4, 1, false, data);
		callback.cancel();
	}

	@Inject(method = "_glUniformMatrix4(IZLjava/nio/FloatBuffer;)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glUniformMatrix4(int location, boolean transpose, FloatBuffer data, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		if (location != -1) MetalBackend.programs().active().floats(location, 4, 4, transpose, data);
		callback.cancel();
	}
}
