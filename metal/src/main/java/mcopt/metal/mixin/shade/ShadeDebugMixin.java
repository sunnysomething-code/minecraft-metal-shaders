/*
 * Copyright 2026 mcopt-shade contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with the
 * License. You may obtain a copy of the License at http://www.apache.org/licenses/LICENSE-2.0. Unless required by applicable
 * law or agreed to in writing, software distributed under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES
 * OR CONDITIONS OF ANY KIND, either express or implied. See the License for the specific language governing permissions and
 * limitations under the License.
 */
package mcopt.metal.mixin.shade;

import java.util.ArrayList;
import java.util.List;
import mcopt.metal.shade.ShadeResolution;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Display the internal world resolution in F3 alongside the window resolution. */
@Mixin(DebugScreenOverlay.class)
abstract class ShadeDebugMixin {
	@Inject(method = "getSystemInformation", at = @At("RETURN"), cancellable = true)
	private void mcopt$worldResolution(CallbackInfoReturnable<List<String>> cir) {
		if ("false".equals(System.getProperty("mcopt.shade.f3"))) return;
		List<String> lines = new ArrayList<>(cir.getReturnValue());
		lines.add(0, ShadeResolution.debugLine());
		cir.setReturnValue(lines);
	}
}
