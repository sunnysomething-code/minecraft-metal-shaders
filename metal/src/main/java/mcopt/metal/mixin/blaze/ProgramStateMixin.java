// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import com.mojang.blaze3d.platform.GlStateManager;
import mcopt.metal.MetalBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;

@Mixin(GlStateManager.class)
public abstract class ProgramStateMixin {

	@Inject(method = "glCreateShader(I)I", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glCreateShader(int type, CallbackInfoReturnable<Integer> callback) {
		if (MetalBackend.active()) callback.setReturnValue(MetalBackend.programs().createShader(type));
	}

	@Inject(method = "glShaderSource(ILjava/util/List;)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glShaderSource(int shader, List<String> chunks, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.programs().source(shader, chunks);
		callback.cancel();
	}

	@Inject(method = "glCompileShader(I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glCompileShader(int shader, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.programs().compile(shader);
		callback.cancel();
	}

	@Inject(method = "glGetShaderi(II)I", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glGetShaderi(int shader, int parameter, CallbackInfoReturnable<Integer> callback) {
		if (MetalBackend.active()) callback.setReturnValue(MetalBackend.programs().shaderParameter(shader, parameter));
	}

	@Inject(method = "glGetShaderInfoLog(II)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glGetShaderInfoLog(int shader, int limit, CallbackInfoReturnable<String> callback) {
		if (MetalBackend.active()) callback.setReturnValue(MetalBackend.programs().shaderLog(shader, limit));
	}

	@Inject(method = "glDeleteShader(I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glDeleteShader(int shader, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.programs().deleteShader(shader);
		callback.cancel();
	}

	@Inject(method = "glCreateProgram()I", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glCreateProgram(CallbackInfoReturnable<Integer> callback) {
		if (MetalBackend.active()) callback.setReturnValue(MetalBackend.programs().createProgram());
	}

	@Inject(method = "glAttachShader(II)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glAttachShader(int program, int shader, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.programs().attach(program, shader);
		callback.cancel();
	}

	@Inject(method = "_glBindAttribLocation(IILjava/lang/CharSequence;)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glBindAttribLocation(int program, int index, CharSequence name, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.programs().bindAttribute(program, index, name.toString());
		callback.cancel();
	}

	@Inject(method = "glLinkProgram(I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glLinkProgram(int program, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.programs().link(program);
		callback.cancel();
	}

	@Inject(method = "glGetProgrami(II)I", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glGetProgrami(int program, int parameter, CallbackInfoReturnable<Integer> callback) {
		if (MetalBackend.active()) callback.setReturnValue(MetalBackend.programs().programParameter(program, parameter));
	}

	@Inject(method = "glGetProgramInfoLog(II)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glGetProgramInfoLog(int program, int limit, CallbackInfoReturnable<String> callback) {
		if (MetalBackend.active()) callback.setReturnValue(MetalBackend.programs().programLog(program, limit));
	}

	@Inject(method = "_glUseProgram(I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glUseProgram(int program, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.programs().use(program);
		callback.cancel();
	}

	@Inject(method = "glDeleteProgram(I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glDeleteProgram(int program, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.programs().deleteProgram(program);
		callback.cancel();
	}

	@Inject(method = "_glGetUniformLocation(ILjava/lang/CharSequence;)I", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glGetUniformLocation(int program, CharSequence name, CallbackInfoReturnable<Integer> callback) {
		if (MetalBackend.active()) callback.setReturnValue(MetalBackend.programs().uniform(program, name.toString()));
	}

	@Inject(method = "_glGetAttribLocation(ILjava/lang/CharSequence;)I", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glGetAttribLocation(int program, CharSequence name, CallbackInfoReturnable<Integer> callback) {
		if (MetalBackend.active()) callback.setReturnValue(MetalBackend.programs().attribute(program, name.toString()));
	}
}
