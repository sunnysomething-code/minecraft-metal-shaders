package mcopt.metal.mixin.alloc;

import mcopt.metal.alloc.PalettePacking;
import net.minecraft.core.IdMap;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerRO;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PalettedContainer.class)
abstract class PalettePackingMixin<T> {
	@Shadow private volatile PalettedContainer.Data<T> data;
	@Shadow public abstract void acquire();
	@Shadow public abstract void release();

	@Inject(method = "pack", at = @At("HEAD"), cancellable = true)
	private void mcopt$pack(IdMap<T> ids, PalettedContainer.Strategy strategy, CallbackInfoReturnable<PalettedContainerRO.PackedData<T>> cir) {
		acquire();
		try {
			var current = data;
			if (current.storage().getSize() == strategy.size())
				cir.setReturnValue(PalettePacking.pack(ids, strategy, current.storage(), current.palette()));
		} finally { release(); }
	}
}
