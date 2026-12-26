// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.Reader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Porting Lib 2.3.13 hands a new resource reader directly to Gson. Gson
 * borrows it and the ZIP provider retains every stream until it is closed.
 * Close only the reader owned by this synchronous resolver invocation. */
@Pseudo
@Mixin(remap = false, targets = "io.github.fabricators_of_create.porting_lib.models.PortingLibModelLoadingRegistry$Resolver")
abstract class ModelReaderMixin {
	@Redirect(method = "resolveModel", require = 1, allow = 1,
		at = @At(value = "INVOKE", target = "Lcom/google/gson/Gson;fromJson(Ljava/io/Reader;Ljava/lang/Class;)Ljava/lang/Object;"))
	private Object mcopt$readAndClose(Gson gson, Reader reader, Class<?> type) throws IOException {
		try (reader) {
			return gson.fromJson(reader, type);
		}
	}
}
