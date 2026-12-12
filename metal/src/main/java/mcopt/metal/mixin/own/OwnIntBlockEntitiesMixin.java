package mcopt.metal.mixin.own;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import mcopt.metal.own.OwnVisible;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Narrow just the block-entity loop. The target still builds its breaking overlays and renders global entities. */
@Mixin(LevelRenderer.class)
abstract class OwnIntBlockEntitiesMixin {
	@Unique private final int[] mcopt$count = new int[1];
	@Unique private final ObjectArrayList<LevelRenderer.RenderChunkInfo> mcopt$candidates = new ObjectArrayList<>();

	@Redirect(method = "renderLevel", at = @At(value = "INVOKE",
		target = "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;iterator()Lit/unimi/dsi/fastutil/objects/ObjectListIterator;"))
	private ObjectListIterator<LevelRenderer.RenderChunkInfo> mcopt$entities(ObjectArrayList<LevelRenderer.RenderChunkInfo> visible) {
		if (!OwnVisible.ON && !OwnVisible.VERIFY) return visible.iterator();
		var sections = OwnVisible.visibleWithBlockEntities(mcopt$count);
		mcopt$candidates.clear();
		for (int i = 0; i < mcopt$count[0]; i++) {
			int index = OwnVisible.position(sections[i]);
			if (index < 0 || index >= visible.size() || visible.get(index).chunk != sections[i]) return visible.iterator();
			if (!sections[i].getCompiledChunk().getRenderableBlockEntities().isEmpty()) mcopt$candidates.add(visible.get(index));
		}
		if (OwnVisible.VERIFY) {
			int i = 0;
			for (var info : visible) {
				if (info.chunk.getCompiledChunk().getRenderableBlockEntities().isEmpty()) continue;
				if (i >= mcopt$candidates.size() || mcopt$candidates.get(i++) != info)
					throw new IllegalStateException("Visible block entity section order mismatch");
			}
			if (i != mcopt$candidates.size()) throw new IllegalStateException("Extra block entity section");
			return visible.iterator();
		}
		return mcopt$candidates.iterator();
	}
}
