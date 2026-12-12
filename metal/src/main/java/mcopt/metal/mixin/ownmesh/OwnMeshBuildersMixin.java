package mcopt.metal.mixin.ownmesh;

import com.mojang.blaze3d.vertex.BufferBuilder;
import mcopt.metal.own.OwnMesher;
import net.minecraft.client.renderer.ChunkBufferBuilderPack;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkBufferBuilderPack.class)
abstract class OwnMeshBuildersMixin {
	@Inject(method = "builder", at = @At("RETURN"), cancellable = true)
	private void mcopt$output(RenderType layer, CallbackInfoReturnable<BufferBuilder> cir) {
		cir.setReturnValue(OwnMesher.builder((ChunkBufferBuilderPack)(Object)this, layer, cir.getReturnValue()));
	}
}
