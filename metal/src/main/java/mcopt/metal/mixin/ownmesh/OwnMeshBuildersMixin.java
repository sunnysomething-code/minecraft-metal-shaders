package mcopt.metal.mixin.ownmesh;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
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
	// ChunkBufferBuilderPack eagerly allocates a vanilla builder per layer per
	// worker. OwnMesher captures these three layers into its own compact quads.
	// Keep a normal growable builder for other users of the pack. The constructor
	// multiplies this hint by six. Translucency and verification retain vanilla sizes.
	@ModifyExpressionValue(method = "method_22706", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/RenderType;bufferSize()I"))
	private static int mcopt$initialSize(int hint, RenderType layer) {
		if (OwnMesher.ON && (layer == RenderType.solid() || layer == RenderType.cutout()
				|| layer == RenderType.cutoutMipped())) return Math.min(hint, 4096);
		return hint;
	}

	@Inject(method = "builder", at = @At("RETURN"), cancellable = true)
	private void mcopt$output(RenderType layer, CallbackInfoReturnable<BufferBuilder> cir) {
		cir.setReturnValue(OwnMesher.builder((ChunkBufferBuilderPack)(Object)this, layer, cir.getReturnValue()));
	}
}
