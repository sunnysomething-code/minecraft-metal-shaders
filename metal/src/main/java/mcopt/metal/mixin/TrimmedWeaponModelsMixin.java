// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
abstract class TrimmedWeaponModelsMixin {
	/**
	 * Tool Trims 3.0.7 adds 245 crossbow and 163 bow overrides. With dynamic
	 * resources, the first visible pillager or skeleton can bake that entire
	 * tree inside a frame. Resolve just these two through the current shaper
	 * after rebuildCache, while the resource loading screen is still up.
	 * Nothing here retains a model, selects a predicate or bypasses a loader.
	 */
	@Inject(method = "onResourceManagerReload", at = @At("TAIL"))
	private void mcopt$prepareTrimmedWeapons(ResourceManager resources, CallbackInfo ci) {
		if (!Boolean.getBoolean("modernfix.config.mixin.perf.dynamic_resources")) return;
		var loader = FabricLoader.getInstance();
		if (!loader.isModLoaded("tool_trims") || !loader.isModLoaded("modernfix")) return;
		var models = ((ItemRenderer)(Object)this).getItemModelShaper();
		models.getItemModel(Items.CROSSBOW);
		models.getItemModel(Items.BOW);
	}
}
