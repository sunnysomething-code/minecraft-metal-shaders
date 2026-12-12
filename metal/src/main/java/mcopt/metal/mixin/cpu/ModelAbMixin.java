package mcopt.metal.mixin.cpu;

import mcopt.metal.cpu.Ab;
import mcopt.metal.cpu.Cpu;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** -Dmcopt.cpu.model=ab: times FeatureRenderDispatcher.renderLevel (where models are built) with the lever alternately off/on. */
@Mixin(LevelRenderer.class)
abstract class ModelAbMixin {
	@Unique private static final Ab mcopt$ab = new Ab("model.renderLevel");

	@Inject(method = "renderLevel", at = @At("HEAD"))
	private void mcopt$begin(CallbackInfo cir) {
		if (Cpu.MODEL_AB) Cpu.modelActive = mcopt$ab.begin();
	}

	@Inject(method = "renderLevel", at = @At("RETURN"))
	private void mcopt$end(CallbackInfo cir) {
		if (Cpu.MODEL_AB) mcopt$ab.end();
	}
}
