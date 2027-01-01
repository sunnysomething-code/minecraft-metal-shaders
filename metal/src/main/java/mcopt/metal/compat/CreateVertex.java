// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.compat;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;

/** Final write only. Create still supplies the transformed position, shifted sprite,
 * shader-aware colour, overlay, mixed light and transformed normal. */
public final class CreateVertex {
	private CreateVertex() {}

	public static void emit(VertexConsumer out, double x, double y, double z, int argb,
			float u, float v, int overlay, int light, float nx, float ny, float nz) {
		// Only the exact vanilla builder has known full-vertex semantics. In particular,
		// outline, decal and combined consumers can override individual attributes.
		if (out.getClass() == BufferBuilder.class) {
			((BufferBuilder) out).vertex((float)x, (float)y, (float)z,
					((argb >>> 16) & 255) / 255f, ((argb >>> 8) & 255) / 255f,
					(argb & 255) / 255f, (argb >>> 24) / 255f,
					u, v, overlay, light, nx, ny, nz);
			return;
		}
		out.vertex(x, y, z).color(argb).uv(u, v).overlayCoords(overlay).uv2(light).normal(nx, ny, nz).endVertex();
	}
}
