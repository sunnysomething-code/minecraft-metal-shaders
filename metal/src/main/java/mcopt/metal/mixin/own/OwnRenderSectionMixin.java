package mcopt.metal.mixin.own;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mcopt.metal.own.OwnTerrain;
import mcopt.metal.own.OwnLife;
import mcopt.metal.own.TerrainDispatcher;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.CompiledChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ChunkRenderDispatcher.RenderChunk.class)
abstract class OwnRenderSectionMixin {
	@Shadow @Final public int index;
	@Shadow @Final ChunkRenderDispatcher field_20833;
	@Shadow public abstract CompiledChunk getCompiledChunk();

	// Includes the reset called from both setOrigin and releaseBuffers.
	@WrapMethod(method = "reset")
	private void mcopt$reset(Operation<Void> original) {
		var lifetime = ((TerrainDispatcher) field_20833).mcopt$lifetime();
		if (!lifetime.enter()) {
			original.call();
			return;
		}
		try {
			if (OwnLife.THROW_TEST > 0) {
				try {
					synchronized (this) { OwnLife.maybeThrow(); }
				} catch (OwnLife.TestException test) {
					if (Thread.holdsLock(this)) throw new AssertionError("Section monitor retained after reset");
				}
			}
			long start = OwnLife.LOCK_STATS ? System.nanoTime() : 0;
			synchronized (this) {
				long locked = OwnLife.LOCK_STATS ? System.nanoTime() : 0;
				CompiledChunk previous = getCompiledChunk();
				original.call();
				OwnTerrain terrain = OwnTerrain.get();
				if (terrain != null && previous != CompiledChunk.UNCOMPILED) {
					((ChunkRenderDispatcher.RenderChunk)(Object)this).updateGlobalBlockEntities(java.util.List.of());
					terrain.cleared(index);
					terrain.released(previous);
				}
				if (OwnLife.LOCK_STATS) OwnLife.lockStats(locked - start, System.nanoTime() - locked);
			}
		} finally {
			lifetime.leave();
		}
	}

	@WrapMethod(method = "cancelTasks")
	private boolean mcopt$cancel(Operation<Boolean> original) {
		synchronized (this) { return original.call(); }
	}
}
