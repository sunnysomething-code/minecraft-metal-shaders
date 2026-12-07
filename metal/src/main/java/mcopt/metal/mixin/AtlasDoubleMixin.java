package mcopt.metal.mixin;

import mcopt.metal.AtlasDouble;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.SpriteLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** -Dmcopt.metal.atlasDouble: the blocks atlas double-buffered (see AtlasDouble). Does nothing without the flag. */
@Mixin(TextureAtlas.class)
public class AtlasDoubleMixin {
	@Inject(method = "upload(Lnet/minecraft/client/renderer/texture/SpriteLoader$Preparations;)V", at = @At("RETURN"))
	private void mcopt$adUploaded(SpriteLoader.Preparations preparations, CallbackInfo ci) {
		if (AtlasDouble.ON) AtlasDouble.uploaded((TextureAtlas) (Object) this);
		mcopt.metal.shade.ShadePbr.atlasUploaded((TextureAtlas)(Object)this, preparations);
	}

	@Inject(method = "clearTextureData()V", at = @At("HEAD"))
	private void mcopt$adRelease(CallbackInfo ci) {
		if (AtlasDouble.ON) AtlasDouble.release((TextureAtlas) (Object) this);
	}

	@Inject(method = "cycleAnimationFrames()V", at = @At("HEAD"))
	private void mcopt$adBefore(CallbackInfo ci) {
		if (AtlasDouble.ON) AtlasDouble.before((TextureAtlas) (Object) this);
	}

	@Inject(method = "cycleAnimationFrames()V", at = @At("RETURN"))
	private void mcopt$adAfter(CallbackInfo ci) {
		if (AtlasDouble.ON) AtlasDouble.after((TextureAtlas) (Object) this);
	}
}
