// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import org.lwjgl.system.MemoryUtil;

/** Pixel layout used by 1.20.1 NativeImage uploads, font pages, lightmaps and readback. */
public final class TexturePixels {
	private int rowLength, skipRows, skipPixels, alignment = 4;

	public void rowLength(int value) { rowLength = nonnegative(value); }
	public void skipRows(int value) { skipRows = nonnegative(value); }
	public void skipPixels(int value) { skipPixels = nonnegative(value); }
	public void alignment(int n) {
		// NativeImage.Format.RGB supplies its component count (3) for a tightly packed native RGB image.
		if (n != 1 && n != 2 && n != 3 && n != 4 && n != 8) throw new IllegalArgumentException("Invalid pixel alignment " + n);
		alignment = n;
	}

	private static int nonnegative(int value) {
		if (value < 0) throw new IllegalArgumentException("Negative pixel layout");
		return value;
	}

	public static int channels(int format) {
		return switch (format) {
			case 0x1903, 0x8229 -> 1; // RED, R8
			case 0x8227, 0x822B -> 2; // RG, RG8
			case 0x1907, 0x8051 -> 3; // RGB, RGB8
			case 0x1908, 0x8058 -> 4; // RGBA, RGBA8
			default -> throw new IllegalArgumentException("Unsupported Blaze3D texture format " + format);
		};
	}

	public long pitch(int width, int components) {
		long bytes = (long)(rowLength == 0 ? width : rowLength) * components;
		return ((bytes + alignment - 1) / alignment) * alignment;
	}

	public long start(int width, int components) {
		return Math.addExact(Math.multiplyExact((long)skipRows, pitch(width, components)), (long)skipPixels * components);
	}

	/** GL adds zero RGB and opaque alpha when a source format has fewer channels. Metal stores RGB8 as RGBA8. */
	public static void copy(long src, long dst, int width, int srcBytes, int srcChannels, int dstBytes, int dstChannels) {
		if (srcBytes == dstBytes && srcChannels == dstChannels && srcBytes == srcChannels) {
			MemoryUtil.memCopy(src, dst, (long)width * srcBytes);
			return;
		}
		for (int x = 0; x < width; x++, src += srcBytes, dst += dstBytes) {
			for (int c = 0; c < dstBytes; c++)
				MemoryUtil.memPutByte(dst + c, c < srcChannels && c < dstChannels ? MemoryUtil.memGetByte(src + c) : (byte)(c == 3 ? 255 : 0));
		}
	}
}
