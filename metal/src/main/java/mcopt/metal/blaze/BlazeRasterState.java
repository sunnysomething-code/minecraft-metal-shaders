// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

/** Render-thread state set by 1.20.1 RenderSystem and shader JSON blend modes. */
public final class BlazeRasterState {
	public boolean cullFront;
	public boolean depthTest, blend, cull, wireframe, polygonOffset;
	public boolean colorLogic;
	public int logicOp = 0x1503; // GL_COPY
	public int compare = ClipDepth.compare(0x201);
	public float offsetFactor, offsetUnits;
	private int srcRgbGl = 1, dstRgbGl;
	public int blendSourceRgb() { return srcRgbGl; }
	public int blendDestinationRgb() { return dstRgbGl; }
	private int srcRgb = 1, dstRgb, srcAlpha = 1, dstAlpha, equation;

	public record Color(int format, int mask, boolean blend, int srcRgb, int dstRgb, int equation, int srcAlpha, int dstAlpha, int logicOp) {}
	public Color color(int format, int mask) {
		// GL color logic operates on fixed-point color buffers only.
		boolean logic = colorLogic && format == 70;
		return new Color(format, mask, blend && !logic, srcRgb, dstRgb, equation, srcAlpha, dstAlpha, logic ? logicOp : 0);
	}
	public void blendFunc(int src, int dst, int srcA, int dstA) {
		srcRgbGl = src; dstRgbGl = dst;
		srcRgb = factor(src); dstRgb = factor(dst); srcAlpha = factor(srcA); dstAlpha = factor(dstA);
	}
	public void equation(int gl) {
		equation = switch (gl) {
			case 0x8006 -> 0; case 0x800A -> 1; case 0x800B -> 2; case 0x8007 -> 3; case 0x8008 -> 4;
			default -> throw new IllegalArgumentException("Unknown blend equation " + gl);
		};
	}
	private static int factor(int gl) {
		return switch (gl) {
			case 0, 1 -> gl;
			case 0x300, 0x301, 0x302, 0x303 -> gl - 0x300 + 2;
			case 0x306, 0x307 -> gl - 0x306 + 6;
			case 0x304, 0x305 -> gl - 0x304 + 8;
			case 0x308 -> 10;
			case 0x8001, 0x8002, 0x8003, 0x8004 -> gl - 0x8001 + 11;
			default -> throw new IllegalArgumentException("Unknown blend factor " + gl);
		};
	}
}
