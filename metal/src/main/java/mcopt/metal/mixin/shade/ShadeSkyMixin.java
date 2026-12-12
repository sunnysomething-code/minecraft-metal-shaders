// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.shade;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.Tesselator;
import mcopt.metal.MetalBackend;
import mcopt.metal.blaze.BlazeSky;
import mcopt.metal.shade.clouds.ShadeClouds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class ShadeSkyMixin {
	@Shadow private VertexBuffer starBuffer;
	@Shadow @Final private static ResourceLocation SUN_LOCATION;
	@Unique private boolean mcopt$cloudLayerDrawn;

	@Inject(method = "renderLevel", at = @At("HEAD"))
	private void mcopt$startSky(CallbackInfo ci) { mcopt$cloudLayerDrawn = false; }

	@WrapOperation(method = "renderSky", at = @At(value = "INVOKE",
		target = "Lcom/mojang/blaze3d/vertex/VertexBuffer;drawWithShader(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V"))
	private void mcopt$disc(VertexBuffer buffer, Matrix4f view, Matrix4f projection, ShaderInstance shader, Operation<Void> draw) {
		if (!MetalBackend.active() || !MetalBackend.targets().drawTarget().world()) {
			draw.call(buffer, view, projection, shader);
			return;
		}
		var targets = MetalBackend.targets();
		var previous = targets.sky;
		targets.sky = buffer == starBuffer ? BlazeSky.STARS : BlazeSky.DISC;
		try {
			draw.call(buffer, view, projection, shader);
			if (targets.sky == BlazeSky.DISC) mcopt$cloudLayerDrawn = ShadeClouds.replacesVanilla();
		} finally { targets.sky = previous; }
	}

	@WrapOperation(method = "renderSky", at = @At(value = "INVOKE",
		target = "Lcom/mojang/blaze3d/vertex/BufferUploader;drawWithShader(Lcom/mojang/blaze3d/vertex/BufferBuilder$RenderedBuffer;)V"))
	private void mcopt$celestial(BufferBuilder.RenderedBuffer buffer, Operation<Void> draw) {
		if (!MetalBackend.active() || !MetalBackend.targets().drawTarget().world()) {
			draw.call(buffer);
			return;
		}
		var targets = MetalBackend.targets();
		var previous = targets.sky;
		if (RenderSystem.getShader() == GameRenderer.getPositionColorShader()) targets.sky = BlazeSky.SUNRISE;
		else {
			targets.sky = BlazeSky.CELESTIAL;
			int sun = Minecraft.getInstance().getTextureManager().getTexture(SUN_LOCATION).getId();
			targets.discRadius = RenderSystem.getShaderTexture(0) == sun ? 30f : 20f;
		}
		try { draw.call(buffer); }
		finally { targets.sky = previous; }
	}

	// 1.20.1 shares particle.json with ordinary particles. Only the precipitation batches
	// get the original wind and atmospheric lighting stages, including mixed snow/rain.
	@WrapOperation(method = "renderSnowAndRain", at = @At(value = "INVOKE",
		target = "Lcom/mojang/blaze3d/vertex/Tesselator;end()V"))
	private void mcopt$precipitation(Tesselator batch, Operation<Void> draw) {
		if (!MetalBackend.active()) {
			draw.call(batch);
			return;
		}
		var targets = MetalBackend.targets();
		boolean previous = targets.precipitation;
		targets.precipitation = true;
		try { draw.call(batch); }
		finally { targets.precipitation = previous; }
	}

	@Inject(method = "renderClouds", at = @At("HEAD"), cancellable = true)
	private void mcopt$compositedClouds(CallbackInfo ci) {
		if (mcopt$cloudLayerDrawn) ci.cancel();
	}
}
