// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import com.mojang.blaze3d.platform.GlStateManager;
import mcopt.metal.MetalBackend;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GlStateManager.class)
abstract class FramebufferStateMixin {
	@Inject(method = "_glBlitFrameBuffer(IIIIIIIIII)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$blit(int sx, int sy, int sr, int st, int dx, int dy, int dr, int dt,
			int mask, int filter, CallbackInfo ci) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().blitFramebuffer(sx, sy, sr, st, dx, dy, dr, dt, mask, filter);
		ci.cancel();
	}

	@Redirect(method = "_glBindFramebuffer(II)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL30;glBindFramebuffer(II)V", remap = false))
	private static void mcopt$framebuffer(int target, int id) {
		if (MetalBackend.active()) MetalBackend.targets().bind(target, id);
		else GL30.glBindFramebuffer(target, id);
	}

	@Redirect(method = "_viewport(IIII)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glViewport(IIII)V", remap = false))
	private static void mcopt$viewport(int x, int y, int w, int h) {
		if (MetalBackend.active()) MetalBackend.targets().viewport(x, y, w, h);
		else GL11.glViewport(x, y, w, h);
	}

	@Redirect(method = "_bindTexture(I)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glBindTexture(II)V", remap = false))
	private static void mcopt$texture(int target, int id) {
		if (MetalBackend.active()) MetalBackend.targets().bindTexture(id);
		else GL11.glBindTexture(target, id);
	}

	@Redirect(method = "glActiveTexture(I)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL13;glActiveTexture(I)V", remap = false))
	private static void mcopt$active(int unit) {
		if (MetalBackend.active()) MetalBackend.targets().activeTexture(unit - 0x84C0);
		else GL13.glActiveTexture(unit);
	}

	@Inject(method = "_enableScissorTest()V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$enableScissor(CallbackInfo ci) {
		if (MetalBackend.active()) { MetalBackend.targets().scissor(true); ci.cancel(); }
	}

	@Inject(method = "_disableScissorTest()V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$disableScissor(CallbackInfo ci) {
		if (MetalBackend.active()) { MetalBackend.targets().scissor(false); ci.cancel(); }
	}

	@Redirect(method = "_scissorBox(IIII)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL20;glScissor(IIII)V", remap = false))
	private static void mcopt$scissor(int x, int y, int w, int h) {
		if (MetalBackend.active()) MetalBackend.targets().scissorBox(x, y, w, h);
		else GL20.glScissor(x, y, w, h);
	}

	@Redirect(method = "_depthMask(Z)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glDepthMask(Z)V", remap = false))
	private static void mcopt$depthMask(boolean on) {
		if (MetalBackend.active()) MetalBackend.targets().depthMask(on);
		else GL11.glDepthMask(on);
	}

	@Redirect(method = "_colorMask(ZZZZ)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glColorMask(ZZZZ)V", remap = false))
	private static void mcopt$colorMask(boolean r, boolean g, boolean b, boolean a) {
		if (MetalBackend.active()) MetalBackend.targets().colorMask(r, g, b, a);
		else GL11.glColorMask(r, g, b, a);
	}

	@Redirect(method = "_clearColor(FFFF)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glClearColor(FFFF)V", remap = false))
	private static void mcopt$clearColor(float r, float g, float b, float a) {
		if (MetalBackend.active()) MetalBackend.targets().clearColor(r, g, b, a);
		else GL11.glClearColor(r, g, b, a);
	}

	@Redirect(method = "_clearDepth(D)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glClearDepth(D)V", remap = false))
	private static void mcopt$clearDepth(double depth) {
		if (MetalBackend.active()) MetalBackend.targets().clearDepth(depth);
		else GL11.glClearDepth(depth);
	}

	@Inject(method = "_clear(IZ)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$clear(int mask, boolean osx, CallbackInfo ci) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().clear(mask);
		ci.cancel();
	}

	@Inject(method = "_getInteger(I)I", at = @At("HEAD"), cancellable = true)
	private static void mcopt$integer(int key, CallbackInfoReturnable<Integer> result) {
		if (!MetalBackend.active()) return;
		result.setReturnValue(switch (key) {
			case 0x0D33 -> 16384;
			case 0x8CA6 -> MetalBackend.targets().drawFramebuffer();
			case 0x8CAA -> MetalBackend.targets().readFramebuffer();
			default -> throw new IllegalArgumentException("Unhandled Metal integer query " + key);
		});
	}

	@Inject(method = "_getString(I)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
	private static void mcopt$string(int key, CallbackInfoReturnable<String> result) {
		if (!MetalBackend.active()) return;
		result.setReturnValue(switch (key) {
			case 0x1F00 -> "Apple";
			case 0x1F01 -> MetalBackend.deviceName();
			case 0x1F02 -> "Metal";
			case 0x1F03 -> ""; // no OpenGL extensions
			default -> throw new IllegalArgumentException("Unhandled Metal string query " + key);
		});
	}
}
