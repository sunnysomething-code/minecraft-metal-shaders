package mcopt.metal.own;

import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.jspecify.annotations.Nullable;

/** Access to the immutable block-state snapshots held by the region for a section compile. */
public interface OwnRegionAccess {
	RenderChunk mcopt$chunk(BlockPos pos);

	/** Compile cache serving this region while our compile runs on it. */
	@Nullable OwnRegion mcopt$own();

	void mcopt$own(@Nullable OwnRegion own);

	interface Copy {
		@Nullable PalettedContainer<BlockState> mcopt$section(int index);

		boolean mcopt$debug();
	}
}
