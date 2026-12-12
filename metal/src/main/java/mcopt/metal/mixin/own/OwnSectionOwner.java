package mcopt.metal.mixin.own;

import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkRenderDispatcher.RenderChunk.class)
public interface OwnSectionOwner {
	@Accessor("field_20833") ChunkRenderDispatcher mcopt$dispatcher();
}
