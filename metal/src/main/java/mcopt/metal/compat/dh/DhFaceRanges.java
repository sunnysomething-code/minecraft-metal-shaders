// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.compat.dh;

import com.seibel.distanthorizons.api.objects.math.DhApiMat4f;
import java.nio.ByteBuffer;

/** Conservative back-face rejection for DH's contiguous runs of opaque rectangles. */
final class DhFaceRanges {
	// At most six consecutive directions. Preserve the original index order and
	// fall back to Metal culling alone on custom or fragmented geometry.
	private final int[] ends = new int[6];
	private final int[] directions = new int[6];
	private final int[] planes = new int[6];
	private int size;

	static boolean perspective(DhApiMat4f m) {
		// Clip x, y, w must project from the same origin as the model offsets.
		// Clockwise in Metal after the vertex shader Y flip is CCW here.
		if (m.m03 != 0 || m.m13 != 0 || m.m33 != 0) return false;
		float det = m.m00 * (m.m11 * m.m32 - m.m12 * m.m31)
			+ m.m01 * (m.m12 * m.m30 - m.m10 * m.m32)
			+ m.m02 * (m.m10 * m.m31 - m.m11 * m.m30);
		return Float.isFinite(det) && det < -1e-6f;
	}

	static DhFaceRanges scan(ByteBuffer data) {
		DhFaceRanges ranges = new DhFaceRanges();
		int last = -1;
		for (int i = data.position(), end = 6; i < data.limit(); i += 4 * DhGeometry.STRIDE, end += 6) {
			int face = data.get(i + 13) & 7;
			if (face >= 6) return null;
			// DH orders its normals Y, Z, X. Use the tag only to select a
			// candidate plane. Prove both triangles' actual winding below.
			int axis = (face / 2 + 1) % 3;
			int p = i + axis * 2;
			int plane = data.getChar(p);
			if (data.getChar(p + 16) != plane || data.getChar(p + 32) != plane || data.getChar(p + 48) != plane)
				return null;
			// dh_terrain.vs applies up to 0.01 block along X and Z. Require
			// equal normal offsets. Tangent offsets cannot reverse a unit edge.
			int mask = axis == 0 ? 3 : axis == 2 ? 48 : 0;
			int micro = data.get(i + 7) & mask;
			if ((data.get(i + 23) & mask) != micro || (data.get(i + 39) & mask) != micro
					|| (data.get(i + 55) & mask) != micro) return null;

			int u = i + ((axis + 1) % 3) * 2, v = i + ((axis + 2) % 3) * 2;
			int u0 = data.getChar(u), v0 = data.getChar(v);
			int u1 = data.getChar(u + 16), v1 = data.getChar(v + 16);
			int u2 = data.getChar(u + 32), v2 = data.getChar(v + 32);
			int u3 = data.getChar(u + 48), v3 = data.getChar(v + 48);
			if (u0 == u2 || v0 == v2) return null;
			boolean positive = (u2 > u0) == (v2 > v0);
			if (u0 == u1 && v1 == v2 && u2 == u3 && v3 == v0) positive = !positive;
			else if (u0 != u3 || v3 != v2 || u2 != u1 || v1 != v0) return null;

			int dir = axis * 2 + (positive ? 1 : 0);
			int k = ranges.size - 1;
			if (dir != last) {
				if (++k == ranges.ends.length) return null;
				ranges.size++;
				ranges.directions[k] = last = dir;
				ranges.planes[k] = plane;
			} else {
				int old = ranges.planes[k];
				ranges.planes[k] = positive ? Math.min(old, plane) : Math.max(old, plane);
			}
			ranges.ends[k] = end;
		}
		return ranges;
	}

	// One bit per skipped run. Keep the entire run if the camera is near
	// any plane in it. Metal still does its normal per-triangle culling.
	int hidden(float x, float y, float z) {
		int mask = 0;
		for (int i = 0; i < size; i++) {
			int dir = directions[i];
			float distance = (dir < 2 ? x : dir < 4 ? y : z) + planes[i];
			if ((dir & 1) != 0 ? distance > 2 : distance < -2) mask |= 1 << i;
		}
		return mask;
	}

	int end(int i) { return ends[i]; }
}
