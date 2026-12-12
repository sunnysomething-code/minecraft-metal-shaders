package mcopt.metal.mixin.own;

import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.List;
import mcopt.metal.own.OwnTerrain;
import mcopt.metal.own.OwnVisible;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class OwnLevelRendererMixin {
	@Shadow @Final private ObjectArrayList<LevelRenderer.RenderChunkInfo> renderChunksInFrustum;
	@Shadow private int lastViewDistance;
	@Unique private final List<RenderChunk> mcopt$visible = new ArrayList<>();

	@Inject(method = "renderLevel", at = @At("HEAD"))
	private void mcopt$init(CallbackInfo ci) { OwnTerrain.init(); }

	@Inject(method = "applyFrustum", at = @At("RETURN"))
	private void mcopt$visibleChunks(CallbackInfo ci) {
		mcopt$visible.clear();
		OwnVisible.cleared();
		for (var info : renderChunksInFrustum) {
			if (OwnVisible.ON || OwnVisible.VERIFY) OwnVisible.added(info.chunk, mcopt$visible.size());
			mcopt$visible.add(info.chunk);
		}
	}

	@Inject(method = {"allChanged", "setLevel"}, at = @At("HEAD"))
	private void mcopt$resetVisible(CallbackInfo ci) {
		mcopt$visible.clear();
		OwnVisible.levelReset();
		OwnVisible.cleared();
	}

	// The translucent resort loop precedes this iterator. Preserve it even on native draws.
	@Inject(method = "renderChunkLayer", at = @At(value = "INVOKE",
		target = "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;listIterator(I)Lit/unimi/dsi/fastutil/objects/ObjectListIterator;"), cancellable = true)
	private void mcopt$terrain(RenderType layer, PoseStack poses, double x, double y, double z, Matrix4f projection, CallbackInfo ci) {
		OwnTerrain terrain = OwnTerrain.get();
		if (terrain == null || !OwnTerrain.takes(layer)) return;
		try {
			// The opaque pass draws both solid and cutout buckets.
			if (layer == RenderType.solid() || layer == RenderType.translucent())
				terrain.drawLayer(layer, new Vec3(x, y, z), poses.last().pose(), projection, lastViewDistance, mcopt$visible);
		} finally {
			Minecraft.getInstance().getProfiler().pop();
			layer.clearRenderState();
		}
		ci.cancel();
	}
}
