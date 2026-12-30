// SPDX-License-Identifier: Apache-2.0
import com.seibel.distanthorizons.api.objects.math.DhApiMat4f;
import com.seibel.distanthorizons.api.enums.config.EDhApiDepthDirection;
import com.seibel.distanthorizons.api.enums.config.EDhApiDepthRange;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.file.Path;
import mcopt.metal.FrameWait;
import mcopt.metal.blaze.ClipDepth;
import mcopt.metal.compat.dh.DhGeometry;
import mcopt.metal.compat.dh.DhUniforms;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class CoreChecks {
	static void check(boolean condition, String message) {
		if (!condition) throw new AssertionError(message);
	}
	static void close(float value, float expected) {
		check(Math.abs(value - expected) < 0.00003f, value + " != " + expected);
	}

	private static void projection(Matrix4f input, float near, float far) {
		var converted = ClipDepth.reversedProjection(input, new Matrix4f());
		check(converted.equals(ClipDepth.reversedProjection(new Matrix4f(input), new Matrix4f(input))), "copy");
		var alias = new Matrix4f(input);
		check(converted.equals(ClipDepth.reversedProjection(alias, alias)), "in-place projection");
		for (float z : new float[]{-near, -far, -(near + far) / 2}) {
			Vector4f p = new Vector4f(0.31f, -0.73f, z, 1);
			Vector4f gl = input.transform(p, new Vector4f()), metal = converted.transform(p, new Vector4f());
			close(metal.x, gl.x); close(metal.y, gl.y); close(metal.w, gl.w);
			close(metal.z / metal.w, (1 - gl.z / gl.w) * 0.5f);
			if (z == -near) close(metal.z / metal.w, 1);
			if (z == -far) close(metal.z / metal.w, 0);
		}
	}

	private static void distantHorizons() {
		var layout = IntBuffer.allocate(25);
		DhGeometry.writeLayout(layout);
		int[] expected = {1,27,16,0,5, 0,27,0,14, 1,27,6,49, 2,27,8,9, 4,27,13,45, 5,27,14,49};
		check(layout.position() == expected.length && java.util.Arrays.equals(expected, layout.array()), "DH vertex descriptor");
		var m = new DhApiMat4f();
		m.m00 = 1; m.m12 = 2; m.m23 = 3; m.m30 = 4; m.m33 = 1;
		var b = ByteBuffer.allocate(160).order(ByteOrder.nativeOrder());
		b.position(8);
		DhUniforms.shared(b, m, -64, true, -2, 7, 1919, 1080, EDhApiDepthRange.NEG_ONE_TO_POS_ONE, EDhApiDepthDirection.FORWARD_Z);
		check(b.position() == 8 + DhUniforms.SHARED_BYTES, "DH shared size");
		check(b.getInt(8) == 1 && b.getFloat(12) == -64 && b.getFloat(16) == 0.01f, "DH packed scalars");
		close(b.getFloat(20), -3185500f);
		close(b.getFloat(24), 7); close(b.getFloat(28), 1919); close(b.getFloat(32), 1080);
		int matrix = 8 + 48;
		close(b.getFloat(matrix), 1); close(b.getFloat(matrix + 8), 2); close(b.getFloat(matrix + 12), 4);
		close(b.getFloat(matrix + 36), 2); close(b.getFloat(matrix + 56), -1);
		DhUniforms.fragment(b, 17, 0.25f, 3, 22, true, false);
		check(b.position() == 8 + DhUniforms.SHARED_BYTES + DhUniforms.FRAGMENT_BYTES, "DH fragment size");
		check(b.getFloat(120) == 17 && b.getInt(128) == 3 && b.getInt(136) == 1 && b.getInt(140) == 0, "DH fragment ABI");
		for (var range : EDhApiDepthRange.values()) for (var direction : EDhApiDepthDirection.values()) {
			b.clear();
			DhUniforms.shared(b, m, 0, false, 0, 0, 1, 1, range, direction);
			boolean reversed = direction == EDhApiDepthDirection.REVERSE_Z;
			close(b.getFloat(48 + 56), range == EDhApiDepthRange.ZERO_TO_POS_ONE
				? (reversed ? 3f : -2f) : (reversed ? 2f : -1f));
		}
		check(mcopt.metal.compat.dh.DhAtlas.mipCount(4096, 256) == 5 && mcopt.metal.compat.dh.DhAtlas.mipCount(2, 1) == 2, "DH tile mip cap");

	}

	// Exercise limiter transitions without sleeping or requiring native timer access.
	private static void frameLimits() throws ReflectiveOperationException {
		FrameWait.afterTick(180);
		check(!FrameWait.alreadyPaced(180), "first cap request uses normal limiter");
		FrameWait.afterTick(180);
		check(FrameWait.alreadyPaced(180), "matching cap moved after ticks");
		FrameWait.afterTick(120);
		check(!FrameWait.alreadyPaced(120), "changing cap reanchors");
		FrameWait.afterTick(120);
		check(!FrameWait.alreadyPaced(240), "limit changed during rendering");
		FrameWait.afterTick(260);
		FrameWait.afterTick(240);
		check(!FrameWait.alreadyPaced(240), "no stale deadline across uncapped frame");
		FrameWait.afterTick(0);
		check(!FrameWait.alreadyPaced(60), "menu fallback");
		FrameWait.afterTick(60);
		check(!FrameWait.alreadyPaced(60), "low cap uses polling limiter");
		var setVsync = FrameWait.class.getDeclaredMethod("setVsync", boolean.class, int.class);
		setVsync.setAccessible(true);
		try {
			setVsync.invoke(null, true, 180);
			FrameWait.alreadyPaced(180);
			FrameWait.afterTick(180);
			check(!FrameWait.alreadyPaced(180), "direct VSync stays in control");
		} finally {
			setVsync.invoke(null, false, 0);
			FrameWait.afterTick(0);
		}
	}

	public static void main(String[] args) throws Exception {
		frameLimits();
		projection(new Matrix4f().setPerspective(1.3f, 1.7f, 0.05f, 4000), 0.05f, 4000);
		projection(new Matrix4f().setFrustum(-1, 2, -3, 4, 1, 900), 1, 900);
		projection(new Matrix4f().setOrtho(0, 854, 480, 0, 1000, 3000), 1000, 3000);
		int[] compare = {0, 4, 2, 6, 1, 5, 3, 7};
		for (int i = 0; i < 8; i++) check(ClipDepth.compare(0x200 + i) == compare[i], "depth compare");
		check(ClipDepth.clearValue(-1) == 1 && ClipDepth.clearValue(2) == 0 && ClipDepth.clearValue(0.25) == 0.75, "depth clear");
		check(mcopt.metal.Clamp.clamp(Long.MAX_VALUE, -10, 10) == 10, "integral clamp");
		check(Float.isNaN(mcopt.metal.Clamp.clamp(Float.NaN, 0f, 1f)), "NaN clamp");
		check(Double.doubleToRawLongBits(mcopt.metal.Clamp.clamp(-0.0, 0.0, 1.0)) == Double.doubleToRawLongBits(+0.0), "signed zero clamp");
		int[] spec = {0x0080e94a, 0x40004030, 0x20002010, 0x80006018};
		int filtered = mcopt.metal.shade.PbrPixels.mip(spec, 2, 2, false)[0];
		check((filtered >>> 8 & 255) == 233 && (filtered >>> 24) == 56, "labPBR material ID and filtered emission");
		int flat = 0xffff8080;
		check(mcopt.metal.shade.PbrPixels.mip(new int[]{flat, flat, flat}, 3, 1, true)[0] == flat, "labPBR flat normal");
		distantHorizons();
		MixinTargets.verify(Path.of(args[0]));
		System.out.println("Passed projection, depth, DH packed layout and game bytecode checks on Java " + Runtime.version());
	}
}
