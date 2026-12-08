// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import com.mojang.blaze3d.platform.GlStateManager;
import mcopt.metal.MetalBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.nio.ByteBuffer;

@Mixin(GlStateManager.class)
public abstract class VertexStateMixin {

	@Inject(method = "_glGenBuffers()I", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glGenBuffers(CallbackInfoReturnable<Integer> callback) {
		if (MetalBackend.active()) callback.setReturnValue(MetalBackend.vertices().newBuffer());
	}

	@Inject(method = "_glGenVertexArrays()I", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glGenVertexArrays(CallbackInfoReturnable<Integer> callback) {
		if (MetalBackend.active()) callback.setReturnValue(MetalBackend.vertices().newArray());
	}

	@Inject(method = "_glBindBuffer(II)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glBindBuffer(int target, int id, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.vertices().bindBuffer(target, id);
		callback.cancel();
	}

	@Inject(method = "_glBindVertexArray(I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glBindVertexArray(int id, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.vertices().bindArray(id);
		callback.cancel();
	}

	@Inject(method = "_glBufferData(ILjava/nio/ByteBuffer;I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glBufferDataIBI(int target, ByteBuffer data, int usage, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.vertices().data(target, data.remaining(), data);
		callback.cancel();
	}

	@Inject(method = "_glBufferData(IJI)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glBufferDataIJI(int target, long bytes, int usage, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.vertices().data(target, bytes, null);
		callback.cancel();
	}

	@Inject(method = "_glMapBuffer(II)Ljava/nio/ByteBuffer;", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glMapBuffer(int target, int access, CallbackInfoReturnable<ByteBuffer> callback) {
		if (MetalBackend.active()) callback.setReturnValue(MetalBackend.vertices().map(target, access));
	}

	@Inject(method = "_glUnmapBuffer(I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glUnmapBuffer(int target, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.vertices().unmap(target);
		callback.cancel();
	}

	@Inject(method = "_glDeleteBuffers(I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glDeleteBuffers(int id, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.vertices().deleteBuffer(id);
		callback.cancel();
	}

	@Inject(method = "_glDeleteVertexArrays(I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glDeleteVertexArrays(int id, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.vertices().deleteArray(id);
		callback.cancel();
	}

	@Inject(method = "_vertexAttribPointer(IIIZIJ)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$vertexAttribPointer(int at, int count, int type, boolean normalized, int stride, long offset, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.vertices().pointer(at, count, type, normalized, stride, offset);
		callback.cancel();
	}

	@Inject(method = "_vertexAttribIPointer(IIIIJ)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$vertexAttribIPointer(int at, int count, int type, int stride, long offset, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.vertices().pointer(at, count, type, false, stride, offset);
		callback.cancel();
	}

	@Inject(method = "_enableVertexAttribArray(I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$enableVertexAttribArray(int at, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.vertices().enable(at, true);
		callback.cancel();
	}

	@Inject(method = "_disableVertexAttribArray(I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$disableVertexAttribArray(int at, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.vertices().enable(at, false);
		callback.cancel();
	}

	@Inject(method = "_drawElements(IIIJ)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$drawElements(int mode, int count, int type, long offset, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.vertices().draw(MetalBackend.programs().active(), MetalBackend.targets(), mode, count, type, offset);
		callback.cancel();
	}
}
