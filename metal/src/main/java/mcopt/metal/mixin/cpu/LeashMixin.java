package mcopt.metal.mixin.cpu;

import mcopt.metal.cpu.Cpu;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A delayed holder id must still be resolved by the client, even when the holder is currently null. */
@Mixin(MobRenderer.class)
abstract class LeashMixin {
	@Redirect(method = "shouldRender(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/client/renderer/culling/Frustum;DDD)Z", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/Mob;getLeashHolder()Lnet/minecraft/world/entity/Entity;"))
	private Entity mcopt$leashHolder(Mob mob) {
		if (Cpu.leashActive && !mob.isLeashed() && ((MobLeashAccess)mob).mcopt$pendingHolder() == 0) return null;
		return mob.getLeashHolder();
	}
}
