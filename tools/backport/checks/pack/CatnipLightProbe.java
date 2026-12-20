// SPDX-License-Identifier: Apache-2.0
package probe.report;

import net.minecraft.world.level.BlockAndTintGetter;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.createmod.catnip.render.ShadeSeparatingSuperByteBuffer", remap = false)
abstract class CatnipLightProbe {
	@Inject(method = "getLight(Lnet/minecraft/class_1920;Lorg/joml/Vector4f;)I", at = @At("RETURN"))
	private static void probe$sample(BlockAndTintGetter view, Vector4f pos, CallbackInfoReturnable<Integer> result) {
		probe.LightSamples.record("Catnip", view, pos.x, pos.y, pos.z, result.getReturnValueI());
	}
}
