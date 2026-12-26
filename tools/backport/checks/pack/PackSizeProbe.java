// SPDX-License-Identifier: Apache-2.0
package probe.report;

import com.mojang.blaze3d.vertex.BufferBuilder;
import java.nio.ByteBuffer;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Inspect initial backing storage only. No references survive the factory call. */
@Mixin(targets = "net.minecraft.class_750", remap = false)
abstract class PackSizeProbe {
	@Inject(method = "method_22706", at = @At("RETURN"))
	private static void probe$initial(RenderType type, CallbackInfoReturnable<BufferBuilder> result)
			throws ReflectiveOperationException {
		var field = BufferBuilder.class.getDeclaredField("field_1555");
		field.setAccessible(true);
		int bytes = ((ByteBuffer) field.get(result.getReturnValue())).capacity();
		String layer = type == RenderType.solid() ? "solid" : type == RenderType.cutout() ? "cutout"
			: type == RenderType.cutoutMipped() ? "mipped" : type == RenderType.translucent() ? "translucent" : "other";
		System.out.println("PROBE chunk builder " + layer + " bytes=" + bytes);
	}
}
