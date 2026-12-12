// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import com.mojang.blaze3d.systems.TimerQuery;
import java.util.Optional;
import mcopt.metal.MetalBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TimerQuery.class)
abstract class TimerQueryMixin {
	// The lazy holder queries GL capabilities before checking ARB_timer_query availability.
	@Inject(method = "getInstance", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glTimer(CallbackInfoReturnable<Optional<TimerQuery>> result) {
		if (MetalBackend.active()) result.setReturnValue(Optional.empty());
	}
}
