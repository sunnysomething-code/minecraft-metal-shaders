package mcopt.metal.own;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Indigo and the vanilla model renderer share the target's face test and chunk builder pack.
 * Keep the renderer-selected cull face, light, tint and layer. Only enclosed leaves are extra occluders. */
public final class OwnFrapi {
	private static final boolean CULL = mcopt.metal.shade.Shade.ENABLED && !"false".equals(System.getProperty("mcopt.shade.cullLeaves"));
	private static final Direction[] DIRECTIONS = Direction.values();
	private static final ThreadLocal<BlockPos.MutableBlockPos> CURSOR = ThreadLocal.withInitial(BlockPos.MutableBlockPos::new);

	private OwnFrapi() {}

	public static boolean enclosed(BlockState state, BlockGetter level, Direction face, BlockPos neighbor) {
		if (!CULL || !(state.getBlock() instanceof LeavesBlock) || !OwnMesher.ON || !OwnMesher.active(level)
				|| !(level.getBlockState(neighbor).getBlock() instanceof LeavesBlock)) return false;
		var cursor = CURSOR.get();
		for (Direction dir : DIRECTIONS) {
			if (dir == face.getOpposite()) continue;
			var other = level.getBlockState(cursor.setWithOffset(neighbor, dir));
			if (!(other.getBlock() instanceof LeavesBlock) && !other.isSolidRender(level, cursor)) return false;
		}
		return true;
	}
}
