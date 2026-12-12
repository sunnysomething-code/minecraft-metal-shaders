package mcopt.metal.mixin.lod;

import mcopt.metal.lod.Lod;
import net.minecraft.client.renderer.GameRenderer;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderer.class)
abstract class LodCameraMixin {
	@ModifyReturnValue(method = "getDepthFar", at = @At("RETURN"))
	private float mcopt$lodFar(float far) {
		float reach = Lod.activeReach();
		return reach > 0 ? Math.max(far, reach * 1.5F + 1024.0F) : far;
	}
}
