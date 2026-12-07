// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** Convert the 1.20.1 OpenGL projection to mcopt's reversed, zero-to-one clip depth.
 * Keep Y unchanged here. Upstream vertex MSL performs the render-target Y flip. */
public final class ClipDepth {
	private ClipDepth() {}

	public static Matrix4f reversedProjection(Matrix4fc gl, Matrix4f out) {
		// z' = (w - z) / 2 in clip space, before perspective division. Works for orthographic and asymmetric projections.
		return out.set(gl)
			.m02((gl.m03() - gl.m02()) * 0.5f).m12((gl.m13() - gl.m12()) * 0.5f)
			.m22((gl.m23() - gl.m22()) * 0.5f).m32((gl.m33() - gl.m32()) * 0.5f);
	}

	/** Input to glClearDepth is already in window space. */
	public static double clearValue(double gl) {
		return 1.0 - Math.max(0.0, Math.min(1.0, gl));
	}

	/** GL enumerant to MTLCompareFunction after reversing the window depth. */
	public static int compare(int function) {
		return switch (function) {
			case 0x0200 -> 0; // NEVER
			case 0x0201 -> 4; // LESS -> greater
			case 0x0202 -> 2; // EQUAL
			case 0x0203 -> 6; // LEQUAL -> greaterEqual
			case 0x0204 -> 1; // GREATER -> less
			case 0x0205 -> 5; // NOTEQUAL
			case 0x0206 -> 3; // GEQUAL -> lessEqual
			case 0x0207 -> 7; // ALWAYS
			default -> throw new IllegalArgumentException("Unknown depth function " + function);
		};
	}
}
