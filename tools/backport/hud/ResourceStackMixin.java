// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Fabric's namespace mixin passes the current result list to its pack
 * redirect via a ThreadLocal. A Resource metadata supplier can point right
 * back to this manager and its key, even after the pack has been retired. */
@Mixin(targets = "net.minecraft.class_3294", priority = 900, remap = false)
abstract class ResourceStackMixin {
	// Accessors resolve after Fabric has merged the field into the manager.
	@Accessor("fabric$getAllResources$resources")
	protected abstract ThreadLocal<List<?>> mcopt$getResourceList();

	@WrapMethod(method = "method_14489(Lnet/minecraft/class_2960;)Ljava/util/List;", require = 1, allow = 1)
	private List<?> mcopt$scopeStack(@Coerce Object id, Operation<List<?>> original) {
		var local = mcopt$getResourceList();
		var outer = local.get();
		try {
			return original.call(id);
		} finally {
			// A nested lookup must hand control back to the outer append operation.
			if (outer == null) local.remove();
			else local.set(outer);
		}
	}
}
