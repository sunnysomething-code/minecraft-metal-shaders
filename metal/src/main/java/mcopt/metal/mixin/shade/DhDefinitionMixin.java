// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.shade;

import com.seibel.distanthorizons.api.enums.config.EDhApiRenderingEngine;
import com.seibel.distanthorizons.common.wrappers.DependencySetup;
import java.util.concurrent.CompletableFuture;
import mcopt.metal.shade.dh.MetalDhDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.seibel.distanthorizons.common.wrappers.DependencySetup", remap = false)
abstract class DhDefinitionMixin {
	@Inject(method = "setRenderingApiBindingsFromConfigAsync", at = @At("HEAD"), cancellable = true)
	private void mcopt$select(CallbackInfoReturnable<CompletableFuture<String>> ci) {
		// 3.4's AUTO path constructs an OpenGL definition before mods receive the init event.
		// Keep DH's API validation, cache invalidation and render-thread binding queue.
		ci.setReturnValue(((DependencySetup)(Object)this).trySetRenderDefinitionAsync(
			MetalDhDefinition.INSTANCE, EDhApiRenderingEngine.API, "Metal Shaders"));
	}
}
