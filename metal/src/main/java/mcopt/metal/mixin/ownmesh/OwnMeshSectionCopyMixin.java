package mcopt.metal.mixin.ownmesh;

import java.util.List;
import mcopt.metal.own.OwnRegionAccess;
import net.minecraft.client.renderer.chunk.RenderChunk;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** The chunk snapshot stores one copied palette per nonempty vertical section. */
@Mixin(RenderChunk.class)
abstract class OwnMeshSectionCopyMixin implements OwnRegionAccess.Copy {
	@Shadow @Final private @Nullable List<@Nullable PalettedContainer<BlockState>> sections;
	@Shadow @Final private boolean debug;

	@Override
	public @Nullable PalettedContainer<BlockState> mcopt$section(int index) {
		return this.sections != null && index >= 0 && index < this.sections.size() ? this.sections.get(index) : null;
	}

	@Override
	public boolean mcopt$debug() {
		return this.debug;
	}
}
