package mcopt.metal.mixin.own;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.BufferBuilder.RenderedBuffer;
import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import mcopt.metal.own.*;
import net.minecraft.Util;
import net.minecraft.client.renderer.ChunkBufferBuilderPack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.*;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** One key per build. Arena writes finish on the meshing worker. Vanilla's upload futures
 * decide when the compiled chunk, including its visibility and block entities, becomes resident. */
@Mixin(RenderChunk.RebuildTask.class)
abstract class OwnRebuildTaskMixin implements OwnQuadHolder {
	@Shadow @Final RenderChunk field_20839;
	@Unique private OwnQuads mcopt$quads;
	@Unique private CompiledChunk mcopt$pending;
	@Unique private long mcopt$origin;
	@Unique private java.util.Collection<net.minecraft.world.level.block.entity.BlockEntity> mcopt$global;

	@Redirect(method = "doTask", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher$RenderChunk;updateGlobalBlockEntities(Ljava/util/Collection;)V"))
	private void mcopt$deferGlobal(RenderChunk section, java.util.Collection<net.minecraft.world.level.block.entity.BlockEntity> entities) {
		mcopt$global = entities;
	}
	@Override public OwnQuads mcopt$quads() { return mcopt$quads; }
	@Override public void mcopt$setQuads(OwnQuads value) { mcopt$quads = value; }

	@Unique private TerrainDispatcher mcopt$dispatcher() {
		return (TerrainDispatcher) ((OwnSectionOwner) field_20839).mcopt$dispatcher();
	}

	@WrapMethod(method = "doTask")
	private CompletableFuture<ChunkTaskResult> mcopt$build(ChunkBufferBuilderPack buffers, Operation<CompletableFuture<ChunkTaskResult>> original) {
		var life = mcopt$dispatcher().mcopt$lifetime();
		if (!life.enter()) return CompletableFuture.completedFuture(ChunkTaskResult.CANCELLED);
		try (var positions = OwnPosTable.beginBuild()) {
			mcopt$origin = field_20839.getOrigin().asLong();
			var future = original.call(buffers);
			CompiledChunk key = mcopt$pending;
			if (key == null) return future.whenComplete((result, error) -> mcopt$global = null);
			return future.whenComplete((result, error) -> {
				mcopt$global = null;
				if ((error != null || result != ChunkTaskResult.SUCCESSFUL) && life.enter()) {
					OwnLife.cancelled();
					try { OwnTerrain.get().released(key); }
					finally { life.leave(); }
				}
			});
		} catch (RuntimeException | Error error) {
			mcopt$global = null;
			if (mcopt$pending != null) OwnTerrain.get().released(mcopt$pending);
			throw error;
		} finally {
			mcopt$quads = null;
			mcopt$pending = null;
			life.leave();
		}
	}

	@ModifyExpressionValue(method = "doTask", at = @At(value = "NEW", target = "net/minecraft/client/renderer/chunk/ChunkRenderDispatcher$CompiledChunk"))
	private CompiledChunk mcopt$compiled(CompiledChunk key) {
		OwnTerrain terrain = OwnTerrain.get();
		if (terrain != null) {
			mcopt$pending = key;
			if (mcopt$quads != null) OwnMesher.store(terrain, key, mcopt$quads);
		}
		return key;
	}

	@Redirect(method = "method_22788", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/chunk/ChunkRenderDispatcher;uploadChunkLayer(Lcom/mojang/blaze3d/vertex/BufferBuilder$RenderedBuffer;Lcom/mojang/blaze3d/vertex/VertexBuffer;)Ljava/util/concurrent/CompletableFuture;"))
	private CompletableFuture<Void> mcopt$store(ChunkRenderDispatcher dispatcher, RenderedBuffer batch, VertexBuffer buffer,
		List<CompletableFuture<Void>> uploads, CompiledChunk key, RenderType layer, RenderedBuffer source) {
		if (mcopt$pending != key || !OwnTerrain.takes(layer)) return dispatcher.uploadChunkLayer(batch, buffer);
		try {
			var vertices = TerrainVertexLayout.metalVertices(batch);
			if (layer == RenderType.translucent()) OwnTerrain.get().storeTranslucent(key, vertices, batch.indexBuffer());
			else OwnTerrain.get().store(key, layer, vertices);
		} finally {
			batch.release();
		}
		return CompletableFuture.completedFuture(null);
	}

	@WrapMethod(method = "method_23619")
	private ChunkTaskResult mcopt$finish(CompiledChunk key, List<?> uploads, Throwable error, Operation<ChunkTaskResult> original) {
		var life = mcopt$dispatcher().mcopt$lifetime();
		if (!life.enter()) return ChunkTaskResult.CANCELLED;
		try {
			OwnLife.delay();
			synchronized (field_20839) {
				// Vanilla reports upload exceptions inside this method. A failed layer must never become resident.
				if (error != null || mcopt$origin != field_20839.getOrigin().asLong()) ((RenderChunk.RebuildTask)(Object)this).cancel();
				return original.call(key, uploads, error);
			}
		} finally { life.leave(); }
	}

	@Redirect(method = "method_23619", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/atomic/AtomicReference;set(Ljava/lang/Object;)V"))
	private void mcopt$publish(AtomicReference<CompiledChunk> reference, Object value) {
		CompiledChunk key = (CompiledChunk)value;
		field_20839.updateGlobalBlockEntities(mcopt$global);
		CompiledChunk previous = reference.getAndSet(key);
		OwnLife.published(key, mcopt$origin);
		if (OwnVisible.ON || OwnVisible.VERIFY) OwnVisible.meshSet(field_20839);
		OwnTerrain terrain = OwnTerrain.get();
		if (terrain != null) {
			BlockPos pos = field_20839.getOrigin();
			terrain.published(field_20839.index, key, pos.getX(), pos.getY(), pos.getZ(), Util.getMillis());
			terrain.released(previous);
		}
	}
}
