// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The OBJ resolver also reads JSON when checking a model for its marker.
 * The caller consumes the parsed tree only, including for non-OBJ assets. */
@Pseudo
@Mixin(remap = false, targets = "io.github.fabricators_of_create.porting_lib.models.obj.ObjLoader")
abstract class ObjReaderMixin {
	@Redirect(method = "tryLoadModelJson", require = 1, allow = 1,
		at = @At(value = "INVOKE", target = "Lcom/google/gson/JsonParser;parseReader(Ljava/io/Reader;)Lcom/google/gson/JsonElement;"))
	private JsonElement mcopt$readMarker(Reader reader) throws IOException {
		try (reader) {
			return JsonParser.parseReader(reader);
		}
	}
}
