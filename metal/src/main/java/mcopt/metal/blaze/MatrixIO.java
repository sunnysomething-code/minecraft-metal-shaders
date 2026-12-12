// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import static org.lwjgl.system.MemoryUtil.memGetFloat;
import static org.lwjgl.system.MemoryUtil.memPutFloat;

/** Column-major Metal float4x4. JOML 1.10.5's address methods assume a particular JVM field layout. */
public final class MatrixIO {
	private MatrixIO() {}

	public static Matrix4f read(Matrix4f destination, long address) {
		return destination.set(
			memGetFloat(address + 0), memGetFloat(address + 4), memGetFloat(address + 8), memGetFloat(address + 12),
			memGetFloat(address + 16), memGetFloat(address + 20), memGetFloat(address + 24), memGetFloat(address + 28),
			memGetFloat(address + 32), memGetFloat(address + 36), memGetFloat(address + 40), memGetFloat(address + 44),
			memGetFloat(address + 48), memGetFloat(address + 52), memGetFloat(address + 56), memGetFloat(address + 60));
	}

	public static void write(Matrix4fc matrix, long address) {
		memPutFloat(address + 0, matrix.m00());
		memPutFloat(address + 4, matrix.m01());
		memPutFloat(address + 8, matrix.m02());
		memPutFloat(address + 12, matrix.m03());
		memPutFloat(address + 16, matrix.m10());
		memPutFloat(address + 20, matrix.m11());
		memPutFloat(address + 24, matrix.m12());
		memPutFloat(address + 28, matrix.m13());
		memPutFloat(address + 32, matrix.m20());
		memPutFloat(address + 36, matrix.m21());
		memPutFloat(address + 40, matrix.m22());
		memPutFloat(address + 44, matrix.m23());
		memPutFloat(address + 48, matrix.m30());
		memPutFloat(address + 52, matrix.m31());
		memPutFloat(address + 56, matrix.m32());
		memPutFloat(address + 60, matrix.m33());
	}
}
