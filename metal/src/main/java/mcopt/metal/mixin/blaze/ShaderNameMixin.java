// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import mcopt.metal.MetalBackend;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShaderInstance.class)
abstract class ShaderNameMixin {
	@Shadow public abstract int getId();
	@Shadow public abstract String getName();

	@Inject(method = "<init>", at = @At("RETURN"))
	private void mcopt$nameProgram(CallbackInfo callback) {
		if (MetalBackend.active()) MetalBackend.programs().name(getId(), getName());
	}
}
