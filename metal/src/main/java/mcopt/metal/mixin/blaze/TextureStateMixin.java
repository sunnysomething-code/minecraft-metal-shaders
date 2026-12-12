// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import com.mojang.blaze3d.platform.GlStateManager;
import java.nio.IntBuffer;
import mcopt.metal.MetalBackend;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GlStateManager.class)
abstract class TextureStateMixin {
	@Redirect(method = "_genTexture()I", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glGenTextures()I", remap = false))
	private static int mcopt$gen() { return MetalBackend.active() ? MetalBackend.targets().newImage() : GL11.glGenTextures(); }

	@Redirect(method = "_genTextures([I)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glGenTextures([I)V", remap = false))
	private static void mcopt$genMany(int[] ids) {
		if (MetalBackend.active()) for (int i = 0; i < ids.length; i++) ids[i] = MetalBackend.targets().newImage();
		else GL11.glGenTextures(ids);
	}

	@Redirect(method = "_deleteTexture(I)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glDeleteTextures(I)V", remap = false))
	private static void mcopt$delete(int id) {
		if (MetalBackend.active()) MetalBackend.targets().deleteImage(id);
		else GL11.glDeleteTextures(id);
	}

	@Redirect(method = "_deleteTextures([I)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glDeleteTextures([I)V", remap = false))
	private static void mcopt$deleteMany(int[] ids) {
		if (MetalBackend.active()) for (int id : ids) MetalBackend.targets().deleteImage(id);
		else GL11.glDeleteTextures(ids);
	}

	@Redirect(method = "_pixelStore(II)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glPixelStorei(II)V", remap = false))
	private static void mcopt$store(int param, int value) {
		if (MetalBackend.active()) MetalBackend.targets().pixelStore(param, value);
		else GL11.glPixelStorei(param, value);
	}

	private static void mcopt$check2D(int target) {
		if (target != 0x0DE1) throw new IllegalArgumentException("Expected a 2D Blaze3D texture");
	}

	@Redirect(method = "_texParameter(III)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glTexParameteri(III)V", remap = false))
	private static void mcopt$parameter(int target, int name, int value) {
		if (!MetalBackend.active()) { GL11.glTexParameteri(target, name, value); return; }
		mcopt$check2D(target);
		MetalBackend.targets().currentImage().parameter(name, value);
	}

	@Redirect(method = "_texParameter(IIF)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glTexParameterf(IIF)V", remap = false))
	private static void mcopt$parameterFloat(int target, int name, float value) {
		if (!MetalBackend.active()) { GL11.glTexParameterf(target, name, value); return; }
		mcopt$check2D(target);
		MetalBackend.targets().currentImage().parameter(name, value);
	}

	@Redirect(method = "_texSubImage2D(IIIIIIIIJ)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glTexSubImage2D(IIIIIIIIJ)V", remap = false))
	private static void mcopt$upload(int target, int level, int x, int y, int w, int h, int format, int type, long data) {
		if (!MetalBackend.active()) { GL11.glTexSubImage2D(target, level, x, y, w, h, format, type, data); return; }
		mcopt$check2D(target);
		var state = MetalBackend.targets();
		state.currentImage().upload(level, x, y, w, h, format, type, data, state.unpack);
	}

	@Redirect(method = "_upload(IIIIILcom/mojang/blaze3d/platform/NativeImage$Format;Ljava/nio/IntBuffer;Ljava/util/function/Consumer;)V",
		at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glTexSubImage2D(IIIIIIIILjava/nio/IntBuffer;)V", remap = false))
	private static void mcopt$uploadBuffer(int target, int level, int x, int y, int w, int h, int format, int type, IntBuffer data) {
		if (!MetalBackend.active()) { GL11.glTexSubImage2D(target, level, x, y, w, h, format, type, data); return; }
		var unpack = MetalBackend.targets().unpack;
		int channels = mcopt.metal.blaze.TexturePixels.channels(format);
		long size = unpack.start(w, channels) + Math.max(0, h - 1L) * unpack.pitch(w, channels) + (long)w * channels;
		if (size > (long)data.remaining() * Integer.BYTES) throw new IllegalArgumentException("Insufficient texture source pixels");
		mcopt$upload(target, level, x, y, w, h, format, type, MemoryUtil.memAddress(data));
	}

	@Redirect(method = "_getTexImage(IIIIJ)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glGetTexImage(IIIIJ)V", remap = false))
	private static void mcopt$read(int target, int level, int format, int type, long dst) {
		if (!MetalBackend.active()) { GL11.glGetTexImage(target, level, format, type, dst); return; }
		mcopt$check2D(target);
		var state = MetalBackend.targets();
		state.readTexture(level, format, type, dst);
	}

	@Redirect(method = "_readPixels(IIIIIILjava/nio/ByteBuffer;)V", at = @At(value = "INVOKE",
		target = "Lorg/lwjgl/opengl/GL11;glReadPixels(IIIIIILjava/nio/ByteBuffer;)V", remap = false))
	private static void mcopt$readBuffer(int x, int y, int w, int h, int format, int type, java.nio.ByteBuffer dst) {
		if (!MetalBackend.active()) { GL11.glReadPixels(x, y, w, h, format, type, dst); return; }
		if (!dst.isDirect() || dst.isReadOnly()) throw new IllegalArgumentException("Expected writable direct pixel buffer");
		var state = MetalBackend.targets();
		state.readPixels(state.readTarget(), x, y, w, h, format, type, MemoryUtil.memAddress(dst), dst.remaining());
	}

	@Redirect(method = "_readPixels(IIIIIIJ)V", at = @At(value = "INVOKE",
		target = "Lorg/lwjgl/opengl/GL11;glReadPixels(IIIIIIJ)V", remap = false))
	private static void mcopt$readAddress(int x, int y, int w, int h, int format, int type, long dst) {
		if (!MetalBackend.active()) { GL11.glReadPixels(x, y, w, h, format, type, dst); return; }
		var state = MetalBackend.targets();
		state.readPixels(state.readTarget(), x, y, w, h, format, type, dst, Long.MAX_VALUE);
	}
}
