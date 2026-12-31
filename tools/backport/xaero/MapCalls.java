// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.maps;

import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.HashMap;
import mcopt.metal.MetalBackend;
import mcopt.metal.blaze.MetalTargets;
import mcopt.metal.blaze.TexturePixels;
import org.lwjgl.system.MemoryUtil;

/** Render-thread map transfers. Keep Xaero's pixel-buffer offsets separate from host addresses. */
public final class MapCalls {
	public interface ShapeCache { void supplyForIOThread(); }
	private static volatile WeakReference<ShapeCache> cache = new WeakReference<>(null);
	public static void register(ShapeCache current) { cache = new WeakReference<>(current); }
	public static ShapeCache shapes() { return cache.get(); }

	private static final int PACK = 35051, UNPACK = 35052, BGRA = 32993, RGBA = 6408, BYTE = 5121;
	private static final int RGBA8 = 32856, RGB8 = 32849;
	private static final HashMap<Integer, Buffer> buffers = new HashMap<>();
	private static final class Buffer {
		ByteBuffer storage;
		boolean mapped;
	}
	private static int pack, unpack, next, error;

	private static MetalTargets targets() { return MetalBackend.targets(); }
	private static void invalid(int code) { if (error == 0) error = code; }
	public static int glGetError() { int code = error; error = 0; return code; }
	public static void glFinish() { targets().endUploads(); MetalBackend.drain(); }
	/** Xaero budgets render-thread upload work. Measure staging and encoding without
	 * charging the preceding world frame to the map. The command buffer retains
	 * each closed staging page. Actual downloads still wait in readTexture. */
	public static void uploadTimingBoundary() { targets().endUploads(); }
	public static void glClearColor(float r, float g, float b, float a) { targets().clearColor(r, g, b, a); }
	public static void glClear(int mask) { targets().clear(mask); }
	public static int glGetInteger(int key) {
		return switch (key) {
			case 3379 -> 16384;
			case 36006 -> targets().drawFramebuffer();
			case 32968 -> targets().raster.blendDestinationRgb();
			case 32969 -> targets().raster.blendSourceRgb();
			default -> { invalid(1280); yield 0; }
		};
	}
	public static void glGetIntegerv(int key, IntBuffer out) { out.put(out.position(), glGetInteger(key)); }

	public static int glGenBuffers() {
		buffers.put(++next, new Buffer());
		return next;
	}
	public static void glDeleteBuffers(int name) {
		if (pack == name) pack = 0;
		if (unpack == name) unpack = 0;
		buffers.remove(name);
	}
	public static void glDeleteBuffers(IntBuffer names) {
		for (int i = names.position(); i < names.limit(); i++) glDeleteBuffers(names.get(i));
	}
	public static void glBindBuffer(int target, int name) {
		if (name != 0 && !buffers.containsKey(name)) { invalid(1282); return; }
		if (target == PACK) pack = name;
		else if (target == UNPACK) unpack = name;
		else invalid(1280);
	}
	private static Buffer bound(int target) {
		Buffer b = buffers.get(target == PACK ? pack : target == UNPACK ? unpack : 0);
		if (b == null) throw new IllegalStateException("No map pixel buffer bound to " + target);
		return b;
	}
	public static void glBufferData(int target, long size, int usage) {
		var b = bound(target);
		if (size < 0 || size > Integer.MAX_VALUE) { invalid(1281); return; }
		b.storage = ByteBuffer.allocateDirect((int)size).order(ByteOrder.nativeOrder());
		b.mapped = false;
	}
	public static ByteBuffer glMapBuffer(int target, int access) {
		return glMapBuffer(target, access, bound(target).storage.capacity(), null);
	}
	public static ByteBuffer glMapBuffer(int target, int access, long length, ByteBuffer old) {
		var b = bound(target);
		if (b.mapped || b.storage == null) { invalid(1282); return null; }
		if (length < 0 || length > b.storage.capacity()) { invalid(1281); return null; }
		b.mapped = true;
		return b.storage.slice(0, (int)length).order(ByteOrder.nativeOrder());
	}
	public static boolean glUnmapBuffer(int target) {
		var b = bound(target);
		if (!b.mapped) { invalid(1282); return false; }
		b.mapped = false;
		return true;
	}

	public static int glGenTextures() { return targets().newImage(); }
	public static void glDeleteTextures(int name) { targets().deleteImage(name); }
	public static void glDeleteTextures(int[] names) { for (int id : names) glDeleteTextures(id); }
	public static void glDeleteTextures(IntBuffer names) {
		for (int i = names.position(); i < names.limit(); i++) glDeleteTextures(names.get(i));
	}
	private static void check(int target) {
		if (target != 3553) throw new IllegalArgumentException("Expected map texture 2D, got " + target);
	}
	public static void glBindTexture(int target, int id) { check(target); com.mojang.blaze3d.platform.GlStateManager._bindTexture(id); }
	public static void glTexParameteri(int target, int key, int value) { glTexParameterf(target, key, value); }
	public static void glTexParameterf(int target, int key, float value) {
		check(target);
		targets().boundParameter(key, value);
	}
	public static void glGenerateMipmap(int target) {
		check(target);
		targets().generateBoundMipmaps();
	}
	public static void attach(int framebuffer, int texture) {
		targets().attachments(framebuffer).attachImage(texture == 0 ? null : targets().image(texture));
	}
	// A compression preference is advisory. Allocate uncompressed storage and report its actual format.
	public static void glHint(int key, int mode) {
		if (key != 34031 || mode < 4352 || mode > 4354) invalid(1280);
	}
	public static int glGetTexLevelParameteri(int target, int level, int key) {
		check(target);
		if (key == 4099 && level == 0) return targets().currentImage().channels() == 3 ? RGB8 : RGBA8;
		invalid(key == 34464 ? 1282 : 1280);
		return 0;
	}
	public static void glCompressedTexImage2D(int t, int l, int fmt, int w, int h, int border, int size, long offset) {
		throw new UnsupportedOperationException("Cannot import precompressed map format " + fmt);
	}
	public static void glCompressedTexImage2D(int t, int l, int fmt, int w, int h, int border, ByteBuffer data) {
		glCompressedTexImage2D(t, l, fmt, w, h, border, data.remaining(), 0);
	}

	private static ByteBuffer region(int id, long offset, ByteBuffer data, TexturePixels layout, int w, int h, int channels) {
		if (w <= 0 || h <= 0 || w > 16384 || h > 16384) throw new IllegalArgumentException("Bad map bounds");
		long start = layout.start(w, channels);
		long size = Math.addExact(Math.multiplyExact(h - 1L, layout.pitch(w, channels)), (long)w * channels);
		if (id != 0) {
			Buffer b = buffers.get(id);
			if (data != null || b.mapped) throw new IllegalStateException("Map transfer while PBO in use");
			data = b.storage;
		}
		if (data == null || !data.isDirect() || offset < 0 || offset > data.remaining() || start > data.remaining() - offset
				|| size > data.remaining() - offset - start)
			throw new IllegalArgumentException("Map transfer exceeds buffer, offset=" + offset + " start=" + start + " bytes=" + size);
		return data.slice(data.position() + (int)offset, (int)(start + size)).order(ByteOrder.nativeOrder());
	}
	private static int channels(int format, int type) {
		if (format == BGRA && (type == 32821 || type == 33639 || type == BYTE)) return 4;
		if (type != BYTE) throw new IllegalArgumentException("Unknown map pixel type " + type);
		return TexturePixels.channels(format);
	}
	// Little-endian BGRA + UNSIGNED_INT_8_8_8_8 stores A,R,G,B. REV stores B,G,R,A.
	static int rgba(int pixel, int type, boolean read) {
		if (type == 32821) return Integer.rotateLeft(pixel, read ? 8 : -8);
		return (pixel & 0xff00ff00) | ((pixel & 255) << 16) | ((pixel >>> 16) & 255);
	}
	private static void convert(ByteBuffer src, ByteBuffer dst, int w, int h, int type, TexturePixels layout, boolean read) {
		int start = (int)layout.start(w, 4), stride = (int)layout.pitch(w, 4);
		for (int y = 0; y < h; y++)
			for (int i = start + y * stride, end = i + 4 * w; i < end; i += 4)
				dst.putInt(i, rgba(src.getInt(i), type, read));
	}
	public static void glTexImage2D(int t, int l, int internal, int w, int h, int border, int fmt, int type, IntBuffer data) {
		check(t);
		var attachment = targets().boundAttachment();
		if (attachment != null) {
			// RadarIconCreator specifies null storage again after creating the matching RGBA8 target.
			if (data != null || unpack != 0 || internal != RGBA8 || l != 0 || border != 0
					|| w != attachment.attachments.width() || h != attachment.attachments.height())
				throw new IllegalArgumentException("Unexpected map framebuffer redefinition");
			return;
		}
		// The icon atlas is also a render destination. Ordinary map tiles remain shader-read only.
		if (data == null && unpack == 0 && internal == RGBA8 && l == 0 && border == 0) {
			targets().currentImage().allocate(RGBA8, w, h, 0, true);
			return;
		}
		var buffer = data == null ? null : MemoryUtil.memByteBuffer(MemoryUtil.memAddress(data), Math.multiplyExact(data.remaining(), 4));
		allocate(t, l, internal, w, h, border, fmt, type, 0, buffer);
		java.lang.ref.Reference.reachabilityFence(data);
	}
	public static void glTexImage2D(int t, int l, int internal, int w, int h, int border, int fmt, int type, long offset) {
		allocate(t, l, internal, w, h, border, fmt, type, offset, null);
	}
	public static void glTexImage2D(int t, int l, int internal, int w, int h, int border, int fmt, int type, ByteBuffer data) {
		allocate(t, l, internal, w, h, border, fmt, type, 0, data);
	}
	private static void allocate(int t, int l, int internal, int w, int h, int border, int fmt, int type, long offset, ByteBuffer data) {
		check(t);
		if (border != 0 || l != 0) { invalid(1281); return; }
		var image = targets().currentImage();
		int levels = 31 - Integer.numberOfLeadingZeros(Math.max(w, h));
		image.allocate(internal == RGB8 || internal == 6407 ? RGB8 : RGBA8, w, h, levels);
		if (data != null || unpack != 0 || offset != 0) upload(t, l, 0, 0, w, h, fmt, type, offset, data);
	}
	public static void glTexSubImage2D(int t, int l, int x, int y, int w, int h, int fmt, int type, long offset) {
		upload(t, l, x, y, w, h, fmt, type, offset, null);
	}
	private static void upload(int t, int l, int x, int y, int w, int h, int fmt, int type, long offset, ByteBuffer data) {
		check(t);
		var layout = targets().unpack;
		var src = region(unpack, offset, data, layout, w, h, channels(fmt, type));
		var pixels = src;
		if (fmt == BGRA) {
			pixels = MemoryUtil.memAlloc(src.remaining());
			convert(src, pixels, w, h, type, layout, false);
		}
		try {
			targets().currentImage().upload(l, x, y, w, h, fmt == BGRA ? RGBA : fmt, BYTE, MemoryUtil.memAddress(pixels), layout);
		} finally {
			if (pixels != src) MemoryUtil.memFree(pixels);
			java.lang.ref.Reference.reachabilityFence(src);
		}
	}
	public static void glGetTexImage(int t, int l, int fmt, int type, long offset) { read(t, l, fmt, type, offset, null); }
	public static void glGetTexImage(int t, int l, int fmt, int type, ByteBuffer data) { read(t, l, fmt, type, 0, data); }
	private static void read(int t, int l, int fmt, int type, long offset, ByteBuffer data) {
		check(t);
		var a = targets().boundAttachment();
		int w = a == null ? Math.max(1, targets().currentImage().width() >> l) : a.attachments.width();
		int h = a == null ? Math.max(1, targets().currentImage().height() >> l) : a.attachments.height();
		var layout = targets().pack;
		var dst = region(pack, offset, data, layout, w, h, channels(fmt, type));
		targets().endUploads();
		targets().readTexture(l, fmt == BGRA ? RGBA : fmt, BYTE, MemoryUtil.memAddress(dst));
		if (fmt == BGRA) convert(dst, dst, w, h, type, layout, true);
		java.lang.ref.Reference.reachabilityFence(dst);
	}
}
