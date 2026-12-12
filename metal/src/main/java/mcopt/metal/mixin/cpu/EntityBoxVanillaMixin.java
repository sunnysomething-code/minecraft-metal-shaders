package mcopt.metal.mixin.cpu;

import mcopt.metal.cpu.EntityBox;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** -Dmcopt.cpu.entityBox: reuse the vanilla frustum bounds for terrain occlusion (see EntityBox). */
@Mixin(EntityRenderer.class)
abstract class EntityBoxVanillaMixin {
	@Redirect(method = "shouldRender", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/Entity;getBoundingBoxForCulling()Lnet/minecraft/world/phys/AABB;"))
	private AABB mcopt$reuse(Entity entity) {
		AABB b = entity.getBoundingBoxForCulling();
		EntityBox.put(entity, b);
		return b;
	}
}
