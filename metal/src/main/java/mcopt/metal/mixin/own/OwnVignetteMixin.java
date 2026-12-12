package mcopt.metal.mixin.own;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mcopt.metal.own.OwnVignette;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Gui.class)
abstract class OwnVignetteMixin {
	@WrapOperation(method = "renderVignette", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIFFIIII)V"))
	private void mcopt$vignette(GuiGraphics gui, ResourceLocation texture, int x, int y, int z, float u, float v,
			int width, int height, int tw, int th, Operation<Void> blit) {
		OwnVignette.drawing = true;
		try { blit.call(gui, texture, x, y, z, u, v, width, height, tw, th); }
		finally { OwnVignette.drawing = false; }
	}
}
