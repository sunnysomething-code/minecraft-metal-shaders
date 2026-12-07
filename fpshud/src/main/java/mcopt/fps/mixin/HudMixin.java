package mcopt.fps.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "NN fps" in the top-left corner while playing. Hidden with the HUD (F1) and while F3 shows its own counter. */
@Mixin(Gui.class)
abstract class HudMixin {
	@Shadow @Final private Minecraft minecraft;

	// The count changes once a second; the label is rebuilt only then, not every frame.
	@Unique private int mcoptFps$shown = -1;
	@Unique private String mcoptFps$label = "";

	@Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;F)V", at = @At("TAIL"))
	private void mcoptFps$draw(GuiGraphics graphics, float partialTick, CallbackInfo ci) {
		if (this.minecraft.options.hideGui || this.minecraft.options.renderDebug || this.minecraft.screen instanceof LevelLoadingScreen) {
			return;
		}
		int fps = this.minecraft.getFps();
		if (fps != this.mcoptFps$shown) {
			this.mcoptFps$shown = fps;
			this.mcoptFps$label = fps + " fps";
		}
		graphics.drawString(this.minecraft.font, this.mcoptFps$label, 2, 2, 0xFFFFFFFF, true);
	}
}
