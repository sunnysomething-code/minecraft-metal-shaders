// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LightTexture.class)
public interface LightTextureAccess {
	@Accessor("lightTexture") DynamicTexture mcopt$image();
	@Invoker("getDarknessGamma") float mcopt$darkness(float partial);
}
