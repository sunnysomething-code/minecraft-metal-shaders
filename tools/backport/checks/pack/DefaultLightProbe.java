// SPDX-License-Identifier: Apache-2.0
package probe.report;

import net.minecraft.world.level.Level;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.createmod.catnip.render.DefaultSuperByteBuffer", remap = false)
abstract class DefaultLightProbe {
	@Inject(method = "getLight(Lnet/minecraft/class_1937;Lorg/joml/Vector4f;)I", at = @At("RETURN"))
	private static void probe$sample(Level view, Vector4f pos, CallbackInfoReturnable<Integer> result) {
		probe.LightSamples.record("Default", view, pos.x, pos.y, pos.z, result.getReturnValueI());
	}
}
