package mcopt.metal.mixin.gen;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import mcopt.metal.lod.GenServerNoise;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseRouter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Install optional native leaves before the chunk builds its own interpolation and caching wrappers. */
@Mixin(NoiseChunk.class)
abstract class GenNoiseChunkMixin {
	@ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/levelgen/RandomState;router()Lnet/minecraft/world/level/levelgen/NoiseRouter;"))
	private NoiseRouter mcopt$nativeNoise(NoiseRouter router) { return GenServerNoise.wrap(router); }
}
