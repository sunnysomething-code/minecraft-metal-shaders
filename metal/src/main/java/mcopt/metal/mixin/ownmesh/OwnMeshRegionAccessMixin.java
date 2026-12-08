package mcopt.metal.mixin.ownmesh;

import mcopt.metal.own.OwnRegion;
import mcopt.metal.own.OwnRegionAccess;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Supplies the same snapshot indexing as RenderChunkRegion.getBlockState. */
@Mixin(RenderChunkRegion.class)
abstract class OwnMeshRegionAccessMixin implements OwnRegionAccess {
	@Shadow @Final private int centerX;
	@Shadow @Final private int centerZ;
	@Shadow @Final protected RenderChunk[][] chunks;

	@Unique private @Nullable OwnRegion mcopt$own;

	@Override
	public @Nullable OwnRegion mcopt$own() {
		return this.mcopt$own;
	}

	@Override
	public void mcopt$own(@Nullable OwnRegion own) {
		this.mcopt$own = own;
	}

	@Override
	public RenderChunk mcopt$chunk(BlockPos pos) {
		int x = SectionPos.blockToSectionCoord(pos.getX()) - this.centerX;
		int z = SectionPos.blockToSectionCoord(pos.getZ()) - this.centerZ;
		return this.chunks[x][z];
	}
}
