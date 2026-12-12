package mcopt.metal.mixin.lod;

import com.mojang.blaze3d.vertex.PoseStack;
import mcopt.metal.lod.Lod;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.*;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class LodLevelRendererMixin {
	@Inject(method = "renderLevel", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/LevelRenderer;compileChunks(Lnet/minecraft/client/Camera;)V"))
	private void mcopt$lodBegin(PoseStack poses, float partial, long time, boolean outline, Camera camera, GameRenderer game,
			LightTexture light, Matrix4f projection, CallbackInfo ci) {
		Lod.beginLevel(camera, poses.last().pose(), projection);
	}

	@Inject(method = "renderLevel", at = @At("RETURN"))
	private void mcopt$lodEnd(CallbackInfo ci) { Lod.endLevel(); }

	@Inject(method = "renderLevel", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/LevelRenderer;renderChunkLayer(Lnet/minecraft/client/renderer/RenderType;Lcom/mojang/blaze3d/vertex/PoseStack;DDDLorg/joml/Matrix4f;)V",
		ordinal = 2, shift = At.Shift.AFTER))
	private void mcopt$lodDraw(CallbackInfo ci) { Lod.drawSolid(); }
}
