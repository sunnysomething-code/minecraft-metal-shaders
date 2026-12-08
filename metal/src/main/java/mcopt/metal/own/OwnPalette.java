package mcopt.metal.own;

import mcopt.metal.mixin.PalettedContainerAccess;
import net.minecraft.world.level.chunk.Palette;
import net.minecraft.world.level.chunk.PalettedContainer;

/** Unpacks a section's palette IDs in storage order, y << 8 | z << 4 | x. */
public final class OwnPalette {
	private OwnPalette() {}

	/** Read storage and palette from the same snapshot. The accessor remaps with the mod JAR. */
	@SuppressWarnings("unchecked")
	public static <T> Palette<T> unpack(PalettedContainer<T> container, int[] ids) {
		var data = ((PalettedContainerAccess<T>) container).mcopt$data();
		data.storage().unpack(ids);
		return data.palette();
	}
}
