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

import com.mojang.blaze3d.pipeline.RenderTarget;
import mcopt.metal.shade.taa.ShadeTaa;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** All 1.20.1 world passes ask Minecraft for the main target during the TAA world interval. */
@Mixin(Minecraft.class)
abstract class ShadeWorldTargetMixin {
	@Inject(method = "getMainRenderTarget()Lcom/mojang/blaze3d/pipeline/RenderTarget;", at = @At("HEAD"), cancellable = true)
	private void mcopt$worldTarget(CallbackInfoReturnable<RenderTarget> result) {
		var target = ShadeTaa.activeWorldTarget();
		if (target != null) result.setReturnValue(target);
	}
}
