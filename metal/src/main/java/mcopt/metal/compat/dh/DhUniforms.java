// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.compat.dh;

import com.seibel.distanthorizons.api.objects.math.DhApiMat4f;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** The original DH MSL structs, packed for a camera-relative draw by DhGeometry. */
public final class DhUniforms {
	public static final int SHARED_BYTES = 112, FRAGMENT_BYTES = 24;
	private DhUniforms() {}

	/** The input is DH's forward-depth, negative-one-to-one projection times camera-relative model-view. */
	public static void shared(ByteBuffer destination, DhApiMat4f gl, int worldY, boolean whiteWorld, float curvatureRatio,
			float frameMod8, int width, int height) {
		ByteBuffer b = destination.order(ByteOrder.nativeOrder());
		b.putInt(whiteWorld ? 1 : 0).putFloat(worldY).putFloat(0.01f);
		b.putFloat(Math.abs(curvatureRatio) > 1f ? 6371000f / curvatureRatio : 0f);
		b.putFloat(frameMod8).putFloat(width).putFloat(height).putInt(0);
		// float3 cameraPos occupies 16 bytes. DhGeometry already subtracts the exact double camera position.
		b.putLong(0).putLong(0);
		// DH fields use row/column indices. MSL consumes each column consecutively. Vertex MSL handles Y.
		column(b, gl.m00, gl.m10, gl.m20, gl.m30);
		column(b, gl.m01, gl.m11, gl.m21, gl.m31);
		column(b, gl.m02, gl.m12, gl.m22, gl.m32);
		column(b, gl.m03, gl.m13, gl.m23, gl.m33);
	}

	private static void column(ByteBuffer b, float x, float y, float z, float w) {
		b.putFloat(x).putFloat(y).putFloat((w - z) * 0.5f).putFloat(w);
	}

	public static void fragment(ByteBuffer b, float clipDistance, float noiseIntensity, int noiseSteps, int noiseDropoff,
			boolean dither, boolean noiseEnabled) {
		b.order(ByteOrder.nativeOrder()).putFloat(clipDistance).putFloat(noiseIntensity).putInt(noiseSteps)
			.putInt(noiseDropoff).putInt(dither ? 1 : 0).putInt(noiseEnabled ? 1 : 0);
	}
}
