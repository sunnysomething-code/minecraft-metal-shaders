// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.lang.reflect.InvocationTargetException;
import java.util.List;

/** Check scope ownership using the packaged adapter without loading Minecraft. */
public final class ResourceStackChecks extends ResourceStackMixin {
	private final ThreadLocal<List<?>> local = ThreadLocal.withInitial(() -> List.of("initial"));
	@Override protected ThreadLocal<List<?>> mcopt$getResourceList() { return local; }

	public static void main(String[] args) throws Exception {
		var self = new ResourceStackChecks();
		var method = ResourceStackMixin.class.getDeclaredMethod("mcopt$scopeStack", Object.class, Operation.class);
		method.setAccessible(true);
		var id = new Object();
		var outer = List.of("outer");
		var inner = List.of("inner");
		var error = new IllegalArgumentException("test");
		for (boolean nested : new boolean[]{true, false}) {
			for (boolean fail : new boolean[]{false, true}) {
				self.local.set(nested ? outer : null);
				Operation<List<?>> lookup = params -> {
					if (params.length != 1 || params[0] != id) throw new AssertionError();
					self.local.set(inner);
					if (fail) throw error;
					return inner;
				};
				try {
					if (method.invoke(self, id, lookup) != inner || fail) throw new AssertionError();
				} catch (InvocationTargetException e) {
					if (!fail || e.getCause() != error) throw e;
				}
				if (nested ? self.local.get() != outer : !List.of("initial").equals(self.local.get()))
					throw new AssertionError("Resource stack scope lost");
			}
		}
		System.out.println("Passed normal, nested and exceptional resource stack cleanup");
	}
}
