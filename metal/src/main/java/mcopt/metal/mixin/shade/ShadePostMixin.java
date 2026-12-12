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
import com.mojang.blaze3d.vertex.PoseStack;
import mcopt.metal.MetalBackend;
import mcopt.metal.shade.ShadeEntity;
import mcopt.metal.shade.ShadePost;
import mcopt.metal.shade.ShadeHooks;
import net.minecraft.client.Camera;
import mcopt.metal.shade.taa.ShadeTaa;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class ShadePostMixin {
	/** Scene depth is still intact here, even on frames which omit the hand. */
	@Inject(method = "renderLevel(FJLcom/mojang/blaze3d/vertex/PoseStack;)V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/vertex/PoseStack;FJZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;)V", shift = At.Shift.AFTER))
	private void mcopt$resolveWorld(CallbackInfo ci) {
		var world = Minecraft.getInstance().getMainRenderTarget();
		ShadeHooks.beforeHand(world);
		var taa = ShadeTaa.activeWorldTarget() != null ? ShadeTaa.get() : null;
		if (taa != null && taa.swapped()) taa.resolve(taa.outputTarget());
		Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
	}

	@WrapOperation(method = "renderLevel", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/GameRenderer;renderItemInHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/Camera;F)V"))
	private void mcopt$hand(GameRenderer game, PoseStack pose, Camera camera, float partial, Operation<Void> original) {
		if (!ShadeEntity.HAND || !ShadePost.active() || !MetalBackend.active()) {
			original.call(game, pose, camera, partial);
			return;
		}
		var target = MetalBackend.targets().drawTarget();
		target.beginHand(ShadeEntity.HAND_FORMAT);
		try { original.call(game, pose, camera, partial); }
		finally { target.endHand(); }
	}
}
