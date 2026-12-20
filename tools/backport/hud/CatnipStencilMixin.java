// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** Marker for the intermediary-only interface transform in CatnipStencil. */
@Pseudo
@Mixin(remap = false, targets = "net.createmod.catnip.gui.element.StencilElement")
interface CatnipStencilMixin {}
