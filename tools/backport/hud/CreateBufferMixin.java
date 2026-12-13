// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "com.moepus.createbetterfps.renderer.SodiumByteBuffer", remap = false)
abstract class CreateBufferMixin {}
