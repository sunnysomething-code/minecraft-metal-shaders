package mcopt.metal.mixin.own;

import mcopt.metal.own.OwnMaterials;
import mcopt.metal.own.OwnMesher;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk.RebuildTask;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native shading on our near terrain (OwnMaterials): the class of every block the compiler visits, for the store pass. */
@Mixin(RebuildTask.class)
abstract class OwnIntCompilerMixin {
	@Inject(method = "compile", at = @At("HEAD"))
	private void mcopt$compileBegin(CallbackInfoReturnable<?> cir) {
		if (OwnMaterials.ON) OwnMaterials.compiling(true);
	}

	@Inject(method = "compile", at = @At("RETURN"))
	private void mcopt$compileEnd(CallbackInfoReturnable<?> cir) {
		if (OwnMaterials.ON) OwnMaterials.compiling(false);
	}

	@Redirect(method = "compile", at = @At(value = "INVOKE",
		ordinal = 0, target = "Lnet/minecraft/client/renderer/chunk/RenderChunkRegion;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private BlockState mcopt$ownMaterial(RenderChunkRegion region, BlockPos pos) {
		BlockState state = region.getBlockState(pos);
		if (OwnMesher.ON || OwnMesher.VERIFY) OwnMesher.block(state);
		if (OwnMaterials.ON) OwnMaterials.block(pos.getX(), pos.getY(), pos.getZ(), state);
		return state;
	}
}
