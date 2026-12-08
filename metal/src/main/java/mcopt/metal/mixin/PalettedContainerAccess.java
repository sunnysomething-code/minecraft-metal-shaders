// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin;

import net.minecraft.world.level.chunk.PalettedContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PalettedContainer.class)
public interface PalettedContainerAccess<T> {
	@Accessor("data")
	PalettedContainer.Data<T> mcopt$data();
}
