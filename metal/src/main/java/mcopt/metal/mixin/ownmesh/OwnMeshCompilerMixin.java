package mcopt.metal.mixin.ownmesh;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mcopt.metal.own.*;
import net.minecraft.client.renderer.ChunkBufferBuilderPack;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk.RebuildTask.CompileResults;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.chunk.VisGraph;
import net.minecraft.client.renderer.chunk.VisibilitySet;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(RenderChunk.RebuildTask.class)
abstract class OwnMeshCompilerMixin {
	@Shadow protected RenderChunkRegion region;
	@Shadow @Final RenderChunk field_20839;

	@Redirect(method = "compile", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/chunk/VisGraph;setOpaque(Lnet/minecraft/core/BlockPos;)V"))
	private void mcopt$opaque(VisGraph graph, BlockPos pos) { OwnMesher.opaque(graph, pos); }

	@Redirect(method = "compile", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/chunk/VisGraph;resolve()Lnet/minecraft/client/renderer/chunk/VisibilitySet;"))
	private VisibilitySet mcopt$resolve(VisGraph graph) { return OwnMesher.resolve(graph); }

	@WrapMethod(method = "compile")
	private CompileResults mcopt$mesh(float x, float y, float z, ChunkBufferBuilderPack pack, Operation<CompileResults> original) {
		if (OwnMeshStats.ON) OwnMeshStats.start();
		try {
			RenderChunkRegion snapshot = region;
			if (snapshot == null || !(OwnMesher.ON || OwnMesher.VERIFY) || OwnTerrain.get() == null)
				return original.call(x, y, z, pack);
			return OwnMesher.capture(pack, snapshot, field_20839.getOrigin().immutable(), () -> original.call(x, y, z, pack),
				((OwnQuadHolder)this)::mcopt$setQuads);
		} finally {
			if (OwnMeshStats.ON) OwnMeshStats.end();
		}
	}

	@Redirect(method = "compile", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;renderLiquid(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/BlockAndTintGetter;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;)V"))
	private void mcopt$water(BlockRenderDispatcher renderer, BlockPos pos, BlockAndTintGetter region, VertexConsumer sink,
		BlockState state, FluidState fluid) {
		var light = OwnMesher.water();
		renderer.renderLiquid(pos, region, light != null && fluid.is(FluidTags.WATER) ? light.wrap(sink) : sink, state, fluid);
	}
}
