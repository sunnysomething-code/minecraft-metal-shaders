// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud;

import mcopt.metal.MetalBackend;
import mcopt.metal.blaze.MetalTargets;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import org.lwjgl.system.MemoryUtil;

/** Share existing Metal state with the production HUD and editor overlays. */
public final class HudState {
	private static MetalTargets state() { return MetalBackend.targets(); }

	public static void beginMask() { state().drawTarget().beginMask(); }
	public static void testMask() { state().drawTarget().testMask(); }
	public static void endMask() { state().drawTarget().endMask(); }

	/** owo copies the main target before binding it as the blur shader's input. */
	public static void glBindFramebuffer(int target, int id) { state().bind(target, id); }
	public static void glBlitFramebuffer(int sx, int sy, int sr, int st, int dx, int dy, int dr, int dt,
			int mask, int filter) {
		state().blitFramebuffer(sx, sy, sr, st, dx, dy, dr, dt, mask, filter);
	}

	public static void glGenerateMipmap(int target) {
		if (target != 0x0DE1) throw new IllegalArgumentException("Expected a 2D map texture, got " + target);
		state().generateBoundMipmaps();
	}

	/** Moonlight saves the level-zero framebuffer texture as Java ARGB integers. */
	public static void glPixelStorei(int key, int value) { state().pixelStore(key, value); }

	public static int glGetTexLevelParameteri(int target, int level, int key) {
		if (target != 3553 || level != 0) throw new IllegalArgumentException("Expected 2D texture level zero");
		var image = state().boundColorAttachment();
		return switch (key) {
			case 4096 -> image.width();
			case 4097 -> image.height();
			default -> throw new IllegalArgumentException("Unexpected texture query " + key);
		};
	}

	public static void glGetTexImage(int target, int level, int format, int type, IntBuffer dst) {
		if (target != 3553 || level != 0 || format != 32993 || type != 33639
				|| !dst.isDirect() || dst.isReadOnly() || dst.order() != ByteOrder.nativeOrder())
			throw new IllegalArgumentException("Expected a writable native ARGB buffer");
		var image = state().boundColorAttachment();
		state().readPixels(image, 0, 0, image.width(), image.height(), format, type,
			MemoryUtil.memAddress(dst), 4L * dst.remaining());
	}

	/** Custom Player Models captures a bottom-origin subrectangle before scaling the preview. */
	public static void glReadPixels(int x, int y, int w, int h, int format, int type, FloatBuffer dst) {
		if (format != 6407 || type != 5126 || !dst.isDirect() || dst.isReadOnly() || dst.order() != ByteOrder.nativeOrder())
			throw new IllegalArgumentException("Expected a writable native RGB float buffer");
		var targets = state();
		targets.readPixels(targets.readTarget(), x, y, w, h, format, type,
			MemoryUtil.memAddress(dst), 4L * dst.remaining(), true);
	}

	public static int glGetInteger(int key) {
		return switch (key) {
			case 36006 -> state().drawFramebuffer();
			case 36010 -> state().readFramebuffer();
			default -> throw new IllegalArgumentException("Unknown framebuffer query " + key);
		};
	}
	public static void glGetIntegerv(int key, int[] values) {
		if (key != 2978 && key != 3088) throw new IllegalArgumentException("Unknown overlay bounds " + key);
		state().readBox(key == 3088, values);
	}
	public static void glViewport(int x, int y, int w, int h) { state().viewport(x, y, w, h); }
	public static void glScissor(int x, int y, int w, int h) { state().scissorBox(x, y, w, h); }

	public static boolean glIsEnabled(int cap) {
		return switch (cap) {
			case 3042 -> state().raster.blend;
			case 3089 -> state().scissorEnabled();
			default -> throw new IllegalArgumentException("Unexpected overlay capability " + cap);
		};
	}
	public static void glEnable(int cap) { clip(cap, true); }
	public static void glDisable(int cap) { clip(cap, false); }
	private static void clip(int cap, boolean enabled) {
		if (cap != 3089) throw new IllegalArgumentException("Expected scissor test, got " + cap);
		state().scissor(enabled);
	}
	public static void glCullFace(int face) {
		if (face != 1028 && face != 1029) throw new IllegalArgumentException("Unsupported cull mode " + face);
		state().raster.cullFront = face == 1028;
	}
	public static void glReadPixels(int x, int y, int w, int h, int format, int type, float[] data) {
		if (format != 6402 || type != 5126 || Math.multiplyExact(w, h) > data.length)
			throw new IllegalArgumentException("Expected float depth capture");
		var targets = state();
		var source = targets.readTarget();
		var buf = MemoryUtil.memAllocFloat(data.length);
		try {
			// Axiom consumes OpenGL rows starting at the bottom. Metal rows start at the top.
			targets.readPixels(source, x, source.height() - y - h, w, h, format, type,
				MemoryUtil.memAddress(buf), 4L * data.length);
			for (int i = 0; i < h; i++) buf.get((h - 1 - i) * w, data, i * w, w);
		} finally { MemoryUtil.memFree(buf); }
	}
}
