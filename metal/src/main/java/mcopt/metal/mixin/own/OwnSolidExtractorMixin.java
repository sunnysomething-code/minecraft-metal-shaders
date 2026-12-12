package mcopt.metal.mixin.own;

import mcopt.metal.own.OwnSolid;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Solid-section occlusion: every section vanilla marks dirty is checked again (OwnSolid; nothing without -Dmcopt.own.solidOcc). */
@Mixin(LevelRenderer.class)
abstract class OwnSolidExtractorMixin {
	@Inject(method = "setSectionDirty(IIIZ)V", at = @At("HEAD"))
	private void mcopt$solidDirty(int sectionX, int sectionY, int sectionZ, boolean playerChanged, CallbackInfo ci) {
		OwnSolid.dirty(sectionX, sectionY, sectionZ);
	}
}
