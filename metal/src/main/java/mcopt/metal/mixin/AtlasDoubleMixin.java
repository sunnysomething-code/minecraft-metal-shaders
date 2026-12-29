package mcopt.metal.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import mcopt.metal.MetalBackend;
import mcopt.metal.blaze.BlazeTexture;
import mcopt.metal.own.AnimCopy;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep texture identity stable across swaps. The named BlazeTexture owns scratch and spare allocations. */
@Mixin(TextureAtlas.class)
public abstract class AtlasDoubleMixin {
	@Shadow private List<?> animatedTextures;
	@Unique private BlazeTexture mcopt$animated;

	@WrapMethod(method = "upload")
	private void mcopt$loadAtlas(SpriteLoader.Preparations preparations, Operation<Void> original) {
		if (MetalBackend.active()) MetalBackend.targets().loadAtlas(() -> original.call(preparations));
		else original.call(preparations);
	}

	@Inject(method = "upload", at = @At("RETURN"))
	private void mcopt$uploaded(SpriteLoader.Preparations preparations, CallbackInfo ci) {
		TextureAtlas atlas = (TextureAtlas)(Object)this;
		if (MetalBackend.active() && !animatedTextures.isEmpty()) {
			boolean alternate = Boolean.getBoolean("mcopt.metal.atlasDouble")
				&& (Boolean.getBoolean("mcopt.metal.atlasDoubleAll") || atlas.location().getPath().endsWith("atlas/blocks.png"));
			mcopt$animated = AnimCopy.configure(atlas, alternate);
		}
		mcopt.metal.shade.ShadePbr.atlasUploaded(atlas, preparations);
	}

	@Inject(method = "clearTextureData", at = @At("HEAD"))
	private void mcopt$release(CallbackInfo ci) { mcopt$animated = null; }

	@WrapMethod(method = "cycleAnimationFrames")
	private void mcopt$animate(Operation<Void> tick) {
		BlazeTexture image = mcopt$animated;
		if (image == null) {
			tick.call();
			return;
		}
		image.beginAnimation();
		try { tick.call(); }
		finally { AnimCopy.finish(image); }
	}
}
