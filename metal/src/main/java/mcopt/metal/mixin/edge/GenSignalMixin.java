package mcopt.metal.mixin.edge;

import mcopt.metal.EdgeCap;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkStatus.class)
abstract class GenSignalMixin {
	@Inject(method = "generate", at = @At("HEAD"))
	private void mcopt$generating(java.util.concurrent.Executor executor, net.minecraft.server.level.ServerLevel level,
			net.minecraft.world.level.chunk.ChunkGenerator generator,
			net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager structures,
			net.minecraft.server.level.ThreadedLevelLightEngine light, java.util.function.Function<?, ?> convert,
			java.util.List<ChunkAccess> neighbors, CallbackInfoReturnable<?> cir) {
		if (!EdgeCap.ON) return;
		ChunkStatus stage = (ChunkStatus)(Object)this;
		if (stage == ChunkStatus.STRUCTURE_STARTS || stage == ChunkStatus.STRUCTURE_REFERENCES || stage == ChunkStatus.BIOMES
				|| stage == ChunkStatus.NOISE || stage == ChunkStatus.FEATURES)
			EdgeCap.generating(neighbors.get(neighbors.size() / 2).getPos());
	}
}
