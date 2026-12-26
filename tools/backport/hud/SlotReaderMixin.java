// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import com.google.gson.Gson;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.io.IOException;
import java.io.Reader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Each 3.7.2 slot loader opens a new reader for one JSON resource. Keep
 * Minecraft's original parser and the loader's per-resource error handling. */
@Pseudo
@Mixin(remap = false, targets = {
	"dev.emi.trinkets.data.EntitySlotLoader",
	"dev.emi.trinkets.data.SlotLoader"
})
abstract class SlotReaderMixin {
	@WrapOperation(method = "prepare(Lnet/minecraft/class_3300;Lnet/minecraft/class_3695;)Ljava/util/Map;",
		require = 1, allow = 1, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/class_3518;method_15276(Lcom/google/gson/Gson;Ljava/io/Reader;Ljava/lang/Class;)Ljava/lang/Object;"))
	private Object mcopt$readSlot(Gson gson, Reader reader, Class<?> type, Operation<Object> parse) throws IOException {
		try (reader) {
			return parse.call(gson, reader, type);
		}
	}
}
