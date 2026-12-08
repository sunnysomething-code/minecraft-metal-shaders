package mcopt.metal.mixin;

import mcopt.metal.MetalBackend;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Alternate storage on each full upload of the 1.20.1 lightmap, so consecutive frames can sample different copies. */
@Mixin(LightTexture.class)
abstract class LightmapDoubleMixin {
	@Unique
	private static final boolean MCOPT_ON = Boolean.getBoolean("mcopt.metal.lightmapDouble");

	@Shadow
	@Final
	private DynamicTexture lightTexture;

	@Inject(method = "updateLightTexture(F)V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/texture/DynamicTexture;upload()V"))
	private void mcopt$alternateUpload(float partialTick, CallbackInfo ci) {
		if (MCOPT_ON && MetalBackend.active()) MetalBackend.targets().doubleBufferUploads(this.lightTexture.getId());
	}
}
