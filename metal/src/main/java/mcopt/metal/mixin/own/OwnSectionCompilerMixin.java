package mcopt.metal.mixin.own;

import mcopt.metal.own.OwnTerrain;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk.RebuildTask;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stats only (-Dmcopt.own.stats): the meshing time of every section compile. */
@Mixin(RebuildTask.class)
abstract class OwnSectionCompilerMixin {
	private static final ThreadLocal<long[]> MCOPT$START = ThreadLocal.withInitial(() -> new long[1]);

	@Inject(method = "compile", at = @At("HEAD"))
	private void mcopt$compileStart(CallbackInfoReturnable<?> cir) {
		if (OwnTerrain.STATS) MCOPT$START.get()[0] = System.nanoTime();
	}

	@Inject(method = "compile", at = @At("RETURN"))
	private void mcopt$compileEnd(CallbackInfoReturnable<?> cir) {
		if (OwnTerrain.STATS) OwnTerrain.compiled(System.nanoTime() - MCOPT$START.get()[0]);
	}
}
