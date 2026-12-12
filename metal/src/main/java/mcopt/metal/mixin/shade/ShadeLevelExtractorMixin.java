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

import mcopt.metal.shade.ShadeEntityCull;
import mcopt.metal.cpu.EntityBox;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class ShadeLevelExtractorMixin {
	@Shadow private ClientLevel level;

	@Inject(method = "renderLevel", at = @At("HEAD"))
	private void mcopt$beginEntityCull(com.mojang.blaze3d.vertex.PoseStack poses, float partial, long time, boolean outline,
		Camera camera, net.minecraft.client.renderer.GameRenderer game, net.minecraft.client.renderer.LightTexture light,
		org.joml.Matrix4f projection, CallbackInfo ci) {
		if (!ShadeEntityCull.ON || level == null) return;
		var pos = camera.getPosition();
		ShadeEntityCull.beginFrame(level, pos.x, pos.y, pos.z);
	}

	@Redirect(method = "renderLevel", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;shouldRender(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDD)Z"))
	private boolean mcopt$visible(EntityRenderDispatcher dispatcher, Entity entity, Frustum frustum, double x, double y, double z) {
		boolean cache = EntityBox.ON && EntityBox.active;
		if (cache) EntityBox.begin(entity);
		try {
			return dispatcher.shouldRender(entity, frustum, x, y, z) && !ShadeEntityCull.isEntityOccluded(level, entity, x, y, z);
		} finally {
			if (cache) EntityBox.clear();
		}
	}

	@Redirect(method = "renderLevel", at = @At(value = "INVOKE", ordinal = 0,
		target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;)V"))
	private void mcopt$blockEntity(net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher dispatcher, BlockEntity entity,
		float partial, com.mojang.blaze3d.vertex.PoseStack poses, net.minecraft.client.renderer.MultiBufferSource buffers) {
		var pos = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		if (!ShadeEntityCull.isBlockEntityOccluded(level, entity, pos.x, pos.y, pos.z)) dispatcher.render(entity, partial, poses, buffers);
	}
}
