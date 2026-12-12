package mcopt.metal.mixin.own;

import com.mojang.blaze3d.vertex.VertexBuffer;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mcopt.metal.own.OwnVignette;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Check the effective blend after ShaderInstance.apply, including alpha writes. */
@Mixin(VertexBuffer.class)
abstract class OwnVignetteShaderMixin {
	@WrapOperation(method = "_drawWithShader", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexBuffer;draw()V"))
	private void mcopt$draw(VertexBuffer buffer, Operation<Void> draw, Matrix4f view, Matrix4f projection, ShaderInstance shader) {
		if (!OwnVignette.drawing || !OwnVignette.skip(shader)) draw.call(buffer);
	}
}
