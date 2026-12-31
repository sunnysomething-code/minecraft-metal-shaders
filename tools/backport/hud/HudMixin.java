// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(priority = 100, remap = false, targets = {
	"net.minecraft.class_442",
	"net.minecraft.class_1948",
	"net.minecraft.class_702",
	"net.minecraft.class_310",
	"net.minecraft.class_757",
	"net.minecraft.class_1043",
	"com.blackgear.vanillabackport.client.api.modules.falling_leaves.LeafColors",
	"net.mehvahdjukaar.moonlight.api.client.texture_renderer.FrameBufferBackedDynamicTexture",
	"com.tom.cpm.client.Panel3dImpl",
	"com.moulberry.axiom.core_rendering.AxiomRenderer",
	"com.moulberry.axiom.utils.BoundFramebufferBackup",
	"com.moulberry.axiom.utils.FramebufferUtils",
	"squeek.appleskin.client.HUDOverlayHandler",
	"io.wispforest.owo.shader.BlurProgram",
	"io.wispforest.owo.ui.base.BaseOwoHandledScreen$SlotComponent",
	"io.wispforest.owo.ui.util.ScissorStack",
	"dev.tr7zw.trender.gui.client.Scissors",
	"dev.tr7zw.trender.gui.client.CottonClientScreen",
	"com.jtorleonstudios.libraryferret.gui.ScrollableTextUI"
})
abstract class HudMixin {}
