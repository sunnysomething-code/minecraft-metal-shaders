// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.io.BufferedReader;
import mcopt.compat.hud.ModelReadBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** ModelManager's block models and blockstates, and the matching Porting Lib resolver. */
@Pseudo
@Mixin(remap = false, targets = {
	"net.minecraft.class_1092",
	"io.github.fabricators_of_create.porting_lib.models.PortingLibModelLoadingRegistry"
})
abstract class ModelOpenMixin {
	@WrapOperation(method = {"method_45898", "method_45890", "getModelJson"}, require = 1, allow = 2,
		at = @At(value = "INVOKE", target = "Lnet/minecraft/class_3298;method_43039()Ljava/io/BufferedReader;"))
	private static BufferedReader mcopt$openModel(@Coerce Object resource, Operation<BufferedReader> original) {
		return ModelReadBuffer.open(resource, original);
	}
}
