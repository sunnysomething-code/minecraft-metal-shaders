package mcopt.metal.mixin.ownmesh;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mcopt.metal.own.OwnFrapi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Block.class)
abstract class OwnMeshFaceMixin {
	@ModifyReturnValue(method = "shouldRenderFace", at = @At("RETURN"))
	private static boolean mcopt$leaf(boolean visible, BlockState state, BlockGetter level, BlockPos pos, Direction face, BlockPos neighbor) {
		return visible && !OwnFrapi.enclosed(state, level, face, neighbor);
	}
}
