// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mcopt.metal.shade.ShadeEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Use Catnip's shader-aware colour path in both the stock and Create Better FPS batches.
 * Leave the global Flywheel backend, tint, packed light, normals and reset logic alone. */
@Pseudo
@Mixin(remap = false, targets = {
	"net.createmod.catnip.render.ShadeSeparatingSuperByteBuffer",
	"com.moepus.createbetterfps.renderer.SodiumByteBuffer"
})
abstract class CreateLightingMixin {
	@ModifyExpressionValue(method = {"renderInto", "defaultRenderInto"}, require = 1, allow = 1,
		at = @At(value = "INVOKE", target = "Ldev/engine_room/flywheel/lib/util/ShadersModHelper;isShaderPackInUse()Z"))
	private boolean mcopt$perPixelDiffuse(boolean original) {
		return original || ShadeEntity.lightsWorldObjects();
	}
}
