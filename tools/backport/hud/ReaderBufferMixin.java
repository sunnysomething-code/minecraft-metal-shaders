// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.io.BufferedReader;
import java.io.Reader;
import mcopt.compat.hud.ModelReadBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.class_3298", remap = false)
abstract class ReaderBufferMixin {
	@WrapOperation(method = "method_43039", require = 1, allow = 1,
		at = @At(value = "NEW", target = "(Ljava/io/Reader;)Ljava/io/BufferedReader;"))
	private BufferedReader mcopt$bufferModel(Reader input, Operation<BufferedReader> original) {
		return ModelReadBuffer.wrap(input, original);
	}
}
