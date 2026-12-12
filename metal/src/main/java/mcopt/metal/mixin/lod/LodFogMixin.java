package mcopt.metal.mixin.lod;

import com.mojang.blaze3d.systems.RenderSystem;
import mcopt.metal.lod.Lod;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FogRenderer.class, priority = 500)
abstract class LodFogMixin {
	@ModifyVariable(method = "setupColor", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private static int mcopt$distance(int chunks) {
		return Math.max(chunks, Math.min(32, (int)(Lod.activeReach() / 16)));
	}

	@Inject(method = "setupFog", at = @At("RETURN"))
	private static void mcopt$lodFog(Camera camera, FogRenderer.FogMode mode, float distance, boolean thick, float partial, CallbackInfo ci) {
		// Stretch only ordinary distance fog. Preserve fluid, weather, effect and mod limits.
		if (thick || camera.getFluidInCamera() != FogType.NONE || RenderSystem.getShaderFogEnd() != distance
				|| RenderSystem.getShaderFogShape() != com.mojang.blaze3d.shaders.FogShape.CYLINDER) return;
		Lod.adjustFog(mode == FogRenderer.FogMode.FOG_SKY);
	}
}
