// SPDX-License-Identifier: Apache-2.0
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import mcopt.metal.compat.CreateVertex;

/** Named 1.20.1 vertex layout check. No Create, Sodium or display required. */
public final class CreateVertexChecks {
	private static final class Wrapped extends BufferBuilder {
		int positions;
		Wrapped() { super(96); }
		@Override public com.mojang.blaze3d.vertex.VertexConsumer vertex(double x, double y, double z) {
			positions++;
			return super.vertex(x, y, z);
		}
	}

	public static void main(String[] args) {
		BufferBuilder old = new BufferBuilder(96), fast = new BufferBuilder(96);
		Wrapped wrapped = new Wrapped();
		for (VertexFormat format : new VertexFormat[]{DefaultVertexFormat.NEW_ENTITY, DefaultVertexFormat.BLOCK}) {
			old.begin(VertexFormat.Mode.QUADS, format);
			fast.begin(VertexFormat.Mode.QUADS, format);
			wrapped.begin(VertexFormat.Mode.QUADS, format);
			wrapped.positions = 0;
			for (int i = 0; i < 256; i++) {
				int color = (i << 24) | ((255 - i) << 16) | ((i ^ 85) << 8) | (i ^ 170);
				int overlay = (i << 16) | (255 - i), light = (i << 20) | (i << 4);
				float x = (i - 91) / 77f, u = i / 255f, v = 1f - u;
				old.vertex(x, -0.0, -x).color(color).uv(u, v).overlayCoords(overlay).uv2(light).normal(x, -x, u).endVertex();
				CreateVertex.emit(fast, x, -0.0, -x, color, u, v, overlay, light, x, -x, u);
				CreateVertex.emit(wrapped, x, -0.0, -x, color, u, v, overlay, light, x, -x, u);
			}
			var a = old.end();
			var b = fast.end();
			var c = wrapped.end();
			try {
				if (wrapped.positions != 256) throw new AssertionError("Bypassed a custom consumer");
				for (var result : new BufferBuilder.RenderedBuffer[]{b, c}) {
					if (result.drawState().vertexCount() != 256) throw new AssertionError("vertex count");
					var ref = a.vertexBuffer();
					var actual = result.vertexBuffer();
					// Both formats end with one unwritten padding byte per vertex.
					for (int offset = 0; offset < 256 * format.getVertexSize(); offset++)
						if ((offset+1) % format.getVertexSize() != 0 && ref.get(offset) != actual.get(offset))
							throw new AssertionError("Create vertex mismatch at byte " + offset);
				}
			} finally {
				c.release();
				b.release();
				a.release();
			}
		}
		System.out.println("Create vertex checks passed for block, entity and wrapped builders");
	}
}
