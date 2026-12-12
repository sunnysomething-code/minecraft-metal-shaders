package mcopt.metal.mixin.own;

import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.concurrent.CompletableFuture;
import mcopt.metal.own.OwnTerrain;
import mcopt.metal.own.TerrainDispatcher;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.CompiledChunk;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$ResortTransparencyTask")
abstract class OwnResortTaskMixin {
	@Shadow @Final private CompiledChunk compiledChunk;
	@Shadow @Final ChunkRenderDispatcher.RenderChunk field_20840;

	@Redirect(method = "doTask", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher;uploadChunkLayer(Lcom/mojang/blaze3d/vertex/BufferBuilder$RenderedBuffer;Lcom/mojang/blaze3d/vertex/VertexBuffer;)Ljava/util/concurrent/CompletableFuture;"))
	private CompletableFuture<Void> mcopt$resort(ChunkRenderDispatcher dispatcher, RenderedBuffer batch, VertexBuffer buffer) {
		OwnTerrain terrain = OwnTerrain.get();
		var life = ((TerrainDispatcher)dispatcher).mcopt$lifetime();
		if (!life.enter()) {
			batch.release();
			return CompletableFuture.completedFuture(null);
		}
		try {
			synchronized (field_20840) {
				if (((OwnIntSectionTaskAccess)this).mcopt$cancelled().get() || field_20840.getCompiledChunk() != compiledChunk) {
					batch.release();
					return CompletableFuture.completedFuture(null);
				}
				if (terrain == null || !terrain.ownsTranslucent(compiledChunk)) return dispatcher.uploadChunkLayer(batch, buffer);
				try {
					terrain.resorted(compiledChunk, batch.indexBuffer());
				} finally {
					batch.release();
				}
				return CompletableFuture.completedFuture(null);
			}
		} finally {
			life.leave();
		}
	}
}
