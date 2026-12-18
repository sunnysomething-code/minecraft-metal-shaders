// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Armor Model API's radiantBurn uses ONE + ONE on target zero. Its GAIN phase
 * then excludes targets 1..7 from that blend. BlazeProgram.pipeline emits
 * exactly one color attachment, so those exclusions are already satisfied.
 * Keep the original setup and teardown of the active target. */
@Pseudo
@Mixin(remap = false, targets = "net.rpg_foundation.armor_api.client.layer.ArmorRenderLayers")
abstract class ArmorLayerMixin {
	@Redirect(method = "lambda$static$3()V", require = 1, allow = 1,
		at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL30;glDisablei(II)V"))
	private static void mcopt$excludeSecondaryBlend(int capability, int target) {
		if (capability != 0x0BE2 || target < 1 || target > 7)
			throw new IllegalStateException("Unexpected armor blend exclusion " + capability + "/" + target);
	}
}
