// SPDX-License-Identifier: Apache-2.0
package probe.report;

import net.minecraft.world.level.BlockAndTintGetter;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.moepus.createbetterfps.renderer.SodiumByteBuffer", remap = false)
abstract class BetterLightProbe {
	@Inject(method = "getLight(Lnet/minecraft/class_1920;Lorg/joml/Vector3f;)I", at = @At("RETURN"))
	private static void probe$sample(BlockAndTintGetter view, Vector3f pos, CallbackInfoReturnable<Integer> result) {
		probe.LightSamples.record("Better", view, pos.x, pos.y, pos.z, result.getReturnValueI());
	}
}
