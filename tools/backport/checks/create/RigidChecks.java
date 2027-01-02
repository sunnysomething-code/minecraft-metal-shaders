// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.compat;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import org.joml.Matrix4f;
import org.joml.Matrix3f;

/** Compare the proposed packed writer with actual 1.20.1 block builder output. */
public class RigidChecks {
	public static void main(String[] args) throws Exception {
		if (args.length == 0) throw new IllegalArgumentException("Missing snapshots");
		for (String name : args) {
			var data = ByteBuffer.wrap(Files.readAllBytes(Path.of(name))).order(ByteOrder.LITTLE_ENDIAN);
			var templates = new HashMap<Integer, int[]>();
			var out = ByteBuffer.allocateDirect(4096 * 32 + 64).order(ByteOrder.LITTLE_ENDIAN);
			int checked = 0, differences = 0;
			float worst = 0;
			while (data.hasRemaining()) {
				int id = data.getInt(), count = data.getInt(), stride = data.getInt(), first = data.getInt();
				if (stride != 32 || count < 4 || count > 4096) throw new AssertionError();
				var m = new Matrix4f(data.asFloatBuffer());
				data.position(data.position()+64);
				var normal = new Matrix3f();
				for (int i=0; i<3; ++i) {
					normal.setColumn(i,data.getFloat(),data.getFloat(),data.getFloat());
					data.getFloat();
				}
				int colour = data.getInt();
				data.getInt();
				int light = data.getInt();
				data.getInt();
				if (first != 0) {
					int[] words = new int[count * 9];
					data.asIntBuffer().get(words);
					templates.put(id, words);
					data.position(data.position() + count * 36);
				}
				int end = 32 + count * 32;
				out.putInt(28, 67).putInt(end, 73);
				RigidBatch.write(templates.get(id), count, out, 32, m, normal, colour, true, light);
				if (out.getInt(28) != 67 || out.getInt(end) != 73) throw new AssertionError("overwrite");
				for (int k = 0; k < count * 8; ++k) {
					int a = data.getInt(), b = out.getInt(32 + k * 4), word = k % 8;
					if (a == b || (word == 7 && ((a ^ b) & 0xffffff) == 0)) continue;
					float delta = Math.abs(Float.intBitsToFloat(a) - Float.intBitsToFloat(b));
					if (word >= 3 || !(delta <= 0.00002f))
						throw new AssertionError("word " + word + " expected " + Integer.toHexString(a) + " actual " + Integer.toHexString(b));
					worst = Math.max(worst, delta);
					differences++;
				}
				checked += count;
			}
			if (checked == 0) throw new AssertionError();
			System.out.println(checked + " verified, differing position words " + differences + ", max " + worst);
		}
	}
}
