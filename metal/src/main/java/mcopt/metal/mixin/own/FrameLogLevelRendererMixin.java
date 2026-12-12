package mcopt.metal.mixin.own;

import mcopt.metal.FrameLog;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Measurement only (-Dmcopt.own.int.frameLog): vanilla's section scheduling and translucent resort scheduling times. */
@Mixin(LevelRenderer.class)
public class FrameLogLevelRendererMixin {
	@Inject(method = "compileChunks", at = @At("HEAD"))
	private void mcopt$frameLogCompileHead(CallbackInfo ci) {
		FrameLog.begin(FrameLog.COMPILE);
	}

	@Inject(method = "compileChunks", at = @At("RETURN"))
	private void mcopt$frameLogCompileReturn(CallbackInfo ci) {
		FrameLog.end(FrameLog.COMPILE);
	}

	@Inject(method = "renderChunkLayer", at = @At("HEAD"))
	private void mcopt$frameLogResortHead(RenderType layer, com.mojang.blaze3d.vertex.PoseStack poses,
			double x, double y, double z, org.joml.Matrix4f projection, CallbackInfo ci) {
		if (layer == RenderType.translucent()) FrameLog.begin(FrameLog.RESORT_SCHED);
	}

	@Inject(method = "renderChunkLayer", at = @At(value = "INVOKE",
		target = "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;listIterator(I)Lit/unimi/dsi/fastutil/objects/ObjectListIterator;"), order = 900)
	private void mcopt$frameLogResortReturn(RenderType layer, com.mojang.blaze3d.vertex.PoseStack poses,
			double x, double y, double z, org.joml.Matrix4f projection, CallbackInfo ci) {
		if (layer == RenderType.translucent()) FrameLog.end(FrameLog.RESORT_SCHED);
	}
}
