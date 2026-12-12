package mcopt.metal.mixin.own;

import mcopt.metal.own.OwnTerrain;
import mcopt.metal.own.TerrainDispatcher;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkRenderDispatcher.class)
abstract class OwnSectionDispatcherMixin implements TerrainDispatcher {
	@Unique private final Lifetime mcopt$life = new Lifetime();

	@Override public Lifetime mcopt$lifetime() { return mcopt$life; }

	@Inject(method = "dispose", at = @At("HEAD"))
	private void mcopt$dispose(CallbackInfo ci) {
		mcopt$life.close(() -> {
			OwnTerrain terrain = OwnTerrain.get();
			if (terrain != null) terrain.disposeAll();
		});
	}
}
