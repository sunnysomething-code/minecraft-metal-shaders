package mcopt.metal.mixin.cpu;

import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Mob.class)
public interface MobLeashAccess {
	@Accessor("delayedLeashHolderId") int mcopt$pendingHolder();
}
