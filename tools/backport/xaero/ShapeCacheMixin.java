// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.maps.mixin;

import mcopt.compat.maps.MapCalls;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "xaero.map.cache.BlockStateShortShapeCache", remap = false)
abstract class ShapeCacheMixin implements MapCalls.ShapeCache {
	@Shadow public abstract void supplyForIOThread();

	@Inject(method = "<init>()V", at = @At("RETURN"))
	private void mcopt$remember(CallbackInfo ci) { MapCalls.register(this); }
}
