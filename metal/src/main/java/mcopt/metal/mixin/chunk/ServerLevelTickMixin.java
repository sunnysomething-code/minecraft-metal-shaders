package mcopt.metal.mixin.chunk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * D3 (-Dmcopt.chunk.ticks=true): ServerLevel.tickChunk's random-tick loop (11.7% of the server thread on the Neo with 200 mobs)
 * without the per-pick work that doesn't change anything: the section's Y comes from one min-section offset per chunk instead of
 * a chain of height-accessor calls per section, and the BlockPos of a pick is only created when its block or fluid state
 * actually ticks. The same LCG steps (Level.randValue, as getBlockRandomPos), the same picks in the same order, the same states
 * read, the same tick calls with the same RandomSource, the same profiler sections.
 */
@Mixin(ServerLevel.class)
abstract class ServerLevelTickMixin {
	// Keep the target's lightning and precipitation work, including its precise random sequence.
	@Inject(method = "tickChunk", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", ordinal = 1, shift = At.Shift.AFTER),
		cancellable = true)
	private void mcopt$randomTicks(LevelChunk chunk, int tickSpeed, CallbackInfo ci) {
		ServerLevel self = (ServerLevel) (Object) this;
		LevelRandAccessor lcg = (LevelRandAccessor) self;
		ChunkPos chunkPos = chunk.getPos();
		int minX = chunkPos.getMinBlockX();
		int minZ = chunkPos.getMinBlockZ();
		ProfilerFiller profiler = self.getProfiler();
		ci.cancel();
		if (tickSpeed > 0) {
			LevelChunkSection[] sections = chunk.getSections();
			int minSectionY = chunk.getMinSection();
			for (int sectionIndex = 0; sectionIndex < sections.length; sectionIndex++) {
				LevelChunkSection section = sections[sectionIndex];
				if (section.isRandomlyTicking()) {
					int minYInSection = SectionPos.sectionToBlockCoord(sectionIndex + minSectionY);
					for (int i = 0; i < tickSpeed; i++) {
						int rand = lcg.mcopt$randValue() * 3 + 1013904223;
						lcg.mcopt$randValue(rand);
						int val = rand >> 2;
						int lx = val & 15, ly = val >> 16 & 15, lz = val >> 8 & 15;
						profiler.push("randomTick");
						BlockState blockState = section.getBlockState(lx, ly, lz);
						BlockPos pos = null;
						if (blockState.isRandomlyTicking()) {
							pos = new BlockPos(minX + lx, minYInSection + ly, minZ + lz);
							blockState.randomTick(self, pos, self.getRandom());
						}

						FluidState fluidState = blockState.getFluidState();
						if (fluidState.isRandomlyTicking()) {
							if (pos == null) pos = new BlockPos(minX + lx, minYInSection + ly, minZ + lz);
							fluidState.randomTick(self, pos, self.getRandom());
						}

						profiler.pop();
					}
				}
			}
		}

		profiler.pop();
	}
}
