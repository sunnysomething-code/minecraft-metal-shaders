package mcopt.metal.mixin.own;

import java.util.BitSet;
import mcopt.metal.own.OwnBlockRenderer;
import mcopt.metal.own.OwnRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep the target's baked models, offsets, face shape calculation and tinting. */
@Mixin(targets = "net.minecraft.client.renderer.block.ModelBlockRenderer$AmbientOcclusionFace")
abstract class OwnIntAoMixin {
	@Shadow @Final float[] brightness;
	@Shadow @Final int[] lightmap;

	@Inject(method = "calculate", at = @At("HEAD"), cancellable = true)
	private void mcopt$cachedAo(BlockAndTintGetter level, BlockState state, BlockPos pos, Direction face, float[] shape,
		BitSet flags, boolean shade, CallbackInfo ci) {
		if (!OwnBlockRenderer.ON) return;
		OwnRegion cache = OwnRegion.forRegion(level);
		if (cache == null) return;
		OwnBlockRenderer.calculate(cache, state, pos, face, shape, flags, shade, brightness, lightmap);
		ci.cancel();
	}
}
