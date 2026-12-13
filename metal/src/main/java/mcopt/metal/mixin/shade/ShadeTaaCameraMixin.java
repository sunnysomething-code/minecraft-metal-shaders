/*
 * Copyright 2026 mcopt-shade contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package mcopt.metal.mixin.shade;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import mcopt.metal.shade.taa.ShadeTaa;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Capture the projection and partial tick passed to the world draw for temporal reprojection. */
@Mixin(LevelRenderer.class)
abstract class ShadeTaaCameraMixin {
	// Vanilla rebinds the main target with bindWrite(false) after clearing the outline
	// and other auxiliary buffers. Their window-sized viewport can survive a reload
	// and displace entities when the TAA world target is smaller than the output.
	@WrapOperation(method = "renderLevel", at = @At(value = "INVOKE",
		target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;bindWrite(Z)V"))
	private void mcopt$restoreWorldViewport(RenderTarget target, boolean viewport, Operation<Void> original) {
		original.call(target, viewport || target == ShadeTaa.activeWorldTarget());
	}

	@Inject(method = "renderLevel(Lcom/mojang/blaze3d/vertex/PoseStack;FJZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;)V", at = @At("HEAD"))
	private void mcopt$temporalCamera(PoseStack pose, float partialTick, long time, boolean outline, Camera camera,
		GameRenderer game, LightTexture light, Matrix4f projection, CallbackInfo ci) {
		if (!ShadeTaa.ON) return;
		ShadeTaa taa = ShadeTaa.get();
		if (taa != null) taa.camera(projection, pose.last().pose(), camera.getPosition(), partialTick);
	}
}
