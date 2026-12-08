package mcopt.metal.mixin;

import mcopt.metal.MetalTexture;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** -Dmcopt.metal.atlasDouble: the texture and view everything samples (swapped between the atlas's two copies). */
@Mixin(AbstractTexture.class)
public interface AtlasDoubleTextureAccess {
	@Accessor("texture")
	void mcopt$adSetTexture(MetalTexture texture);

	@Accessor("textureView")
	void mcopt$adSetTextureView(MetalTexture.View view);

	@Accessor("textureView")
	MetalTexture.View mcopt$adTextureView();
}
