// SPDX-License-Identifier: Apache-2.0
package probe;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Use the actual Create connector between pre-placed shafts in the private Create test level. */
public final class BeltFixture {
	private static final BlockPos START = new BlockPos(21, 100, -76);
	private static final BlockPos END = START.east(6);

	public static void connect(Level level) {
		if (level.isClientSide()) throw new IllegalStateException("Expected integrated server level");
		try {
			var item = Class.forName("com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem");
			Class<?>[] args = {Level.class, BlockPos.class, BlockPos.class};
			if (!Boolean.TRUE.equals(item.getMethod("canConnect", args).invoke(null, level, START, END)))
				throw new IllegalStateException("Expected two compatible shafts");
			for (int i = 1; i < 6; i++)
				if (!level.isEmptyBlock(START.east(i))) throw new IllegalStateException("Belt path occupied");
			item.getMethod("createBelts", args).invoke(null, level, START, END);
			System.out.println("PROBE connected belt");
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	public static void check(Level level) throws ReflectiveOperationException {
		var type = Class.forName("com.simibubi.create.content.kinetics.belt.BeltBlockEntity");
		Object controller = null;
		float speed = 0;
		for (int i = 0; i < 7; i++) {
			var be = level.getBlockEntity(START.east(i));
			if (!type.isInstance(be)) throw new AssertionError("Missing belt segment " + i);
			Object current = type.getMethod("getControllerBE").invoke(be);
			if (current == null || (i > 0 && current != controller)) throw new AssertionError("Broken belt controller");
			controller = current;
			float v = (float) type.getMethod("getBeltMovementSpeed").invoke(be);
			if (!Float.isFinite(v) || v == 0 || (i > 0 && v != speed)) throw new AssertionError("Belt speed " + v);
			speed = v;
		}
		if (type.getField("beltLength").getInt(controller) != 7) throw new AssertionError("Belt length");
		System.out.println("PROBE 7 belt segments, shared controller, speed " + speed);
	}
}
