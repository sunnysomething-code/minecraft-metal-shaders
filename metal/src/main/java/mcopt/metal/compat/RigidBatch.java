// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.compat;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;

/** Experimental CPU expansion for block batches. Preserve the original builder,
 * vertex order, upload and next-frame shadow stream. No template is retained. */
public final class RigidBatch {
	public interface Destination { boolean mcopt$reserveRigid(int count); }

	private static final class Template {
		static final VarHandle DATA = findData();
		private static VarHandle findData() {
			try {
				Class<?> c = Class.forName("net.createmod.catnip.render.TemplateMesh");
				if (c.getField("INT_STRIDE").getInt(null) != 9) return null;
				return MethodHandles.privateLookupIn(c, MethodHandles.lookup()).findVarHandle(c, "data", int[].class);
			} catch (ReflectiveOperationException | SecurityException e) {
				return null;
			}
		}
	}

	// Return the count for Create's existing loop. A zero skips only the vertices
	// emitted here, never the enclosing reset or the adapter's lighting lifecycle.
	public static int emit(int count, Object mesh, VertexConsumer dest, Matrix4f model, Matrix3f normal,
			boolean diffuse, boolean levelLight, Object shift, int colour, boolean customLight, int light) {
		if (diffuse || levelLight || shift != null || count < 4 || count > 4096 || (count & 3) != 0
				|| dest.getClass() != BufferBuilder.class || !(dest instanceof Destination target)
				|| Template.DATA == null) return count;
		String type = mesh.getClass().getName();
		if (!type.equals("net.createmod.catnip.render.TemplateMesh")
				&& !type.equals("net.createmod.catnip.render.MutableTemplateMesh")) return count;
		int[] words = (int[])Template.DATA.get(mesh);
		BufferBuilder builder = (BufferBuilder)dest;
		if (words == null || count > words.length / 9 || builder.buffer.order() != ByteOrder.LITTLE_ENDIAN
				|| !target.mcopt$reserveRigid(count)) return count;
		int offset = builder.nextElementByte;
		write(words, count, builder.buffer, offset, model, normal, colour, customLight, light);
		builder.nextElementByte = offset + count * 32;
		builder.vertices += count;
		return 0;
	}

	private static int channel(int a, int b) { return ((a & 255) * (b & 255) + 255) >>> 8; }
	private static int modulate(int a, int b) {
		return channel(a, b) | channel(a >>> 8, b >>> 8) << 8
				| channel(a >>> 16, b >>> 16) << 16 | channel(a >>> 24, b >>> 24) << 24;
	}
	private static int pack(float n) { return (int)(Math.min(1f, Math.max(-1f, n)) * 127f) & 255; }

	static void write(int[] src, int count, ByteBuffer out, int at, Matrix4f m, Matrix3f r,
			int colour, boolean customLight, int light) {
		for (int i = 0; i < count * 9; i += 9, at += 32) {
			float x = Float.intBitsToFloat(src[i]), y = Float.intBitsToFloat(src[i+1]), z = Float.intBitsToFloat(src[i+2]);
			out.putFloat(at, m.m00()*x + (m.m10()*y + (m.m20()*z + m.m30())));
			out.putFloat(at+4, m.m01()*x + (m.m11()*y + (m.m21()*z + m.m31())));
			out.putFloat(at+8, m.m02()*x + (m.m12()*y + (m.m22()*z + m.m32())));
			out.putInt(at+12, colour == -1 ? src[i+3] : modulate(src[i+3], colour));
			out.putInt(at+16, src[i+4]);
			out.putInt(at+20, src[i+5]);
			int l = src[i+7];
			if (customLight) l = LightTexture.pack(Math.max(LightTexture.block(l), LightTexture.block(light)),
					Math.max(LightTexture.sky(l), LightTexture.sky(light)));
			out.putInt(at+24, l);
			int n = src[i+8];
			float a = (byte)n / 127f, b = (byte)(n >>> 8) / 127f, c = (byte)(n >>> 16) / 127f;
			int nx = pack(r.m00()*a + (r.m10()*b + r.m20()*c));
			int ny = pack(r.m01()*a + (r.m11()*b + r.m21()*c));
			int nz = pack(r.m02()*a + (r.m12()*b + r.m22()*c));
			out.putInt(at+28, nx | ny << 8 | nz << 16);
		}
	}
}
