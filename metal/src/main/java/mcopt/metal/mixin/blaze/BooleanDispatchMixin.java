// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import org.spongepowered.asm.mixin.Mixin;

/** GlStateManager delegates glEnable and glDisable to this private helper. */
@Mixin(targets = "com.mojang.blaze3d.platform.GlStateManager$BooleanState")
abstract class BooleanDispatchMixin {}
