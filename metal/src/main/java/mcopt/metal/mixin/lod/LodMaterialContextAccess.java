package mcopt.metal.mixin.lod;

import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Evaluate the world's surface rules on sampled columns without loading any real chunk. */
@Mixin(SurfaceRules.Context.class)
public interface LodMaterialContextAccess {
	@Invoker("<init>")
	static SurfaceRules.Context create(SurfaceSystem system, RandomState state, ChunkAccess chunk, NoiseChunk noise,
			Function<BlockPos, Holder<Biome>> biome, Registry<Biome> registry, WorldGenerationContext context) {
		throw new AssertionError();
	}

	@Mutable @Accessor("steep") void mcopt$steep(SurfaceRules.Condition condition);
	@Invoker("updateXZ") void mcopt$updateXZ(int x, int z);
	@Invoker("updateY") void mcopt$updateY(int above, int below, int water, int x, int y, int z);
	@Accessor("surfaceDepth") int mcopt$surfaceDepth();
	@Accessor("lastUpdateXZ") long mcopt$lastUpdateXZ();
	@Accessor("lastMinSurfaceLevelUpdate") void mcopt$setLastMinSurfaceLevelUpdate(long update);
	@Accessor("minSurfaceLevel") void mcopt$setMinSurfaceLevel(int level);
}
