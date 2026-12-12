// SPDX-License-Identifier: Apache-2.0
import java.util.Arrays;
import java.util.Random;
import mcopt.metal.alloc.PalettePacking;
import net.minecraft.core.IdMapper;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerRO;

/** Mapped classes only. Exercise palette transitions without initializing any game registries. */
public final class PaletteChecks {
	private static long[] words(PalettedContainerRO.PackedData<?> p) {
		return p.storage().map(java.util.stream.LongStream::toArray).orElseGet(() -> new long[0]);
	}

	public static void main(String[] args) throws Exception {
		var field = PalettedContainer.class.getDeclaredField("data");
		field.setAccessible(true);
		var random = new Random(123);
		IdMapper<String> ids = new IdMapper<>();
		for (int i = 0; i < 1024; i++) ids.add("entry" + i);
		int checked = 0;
		for (int side : new int[]{16, 4}) {
			var scheme = side == 16 ? PalettedContainer.Strategy.SECTION_STATES : PalettedContainer.Strategy.SECTION_BIOMES;
			for (int unique : new int[]{1, 2, 4, 8, 9, 16, 17, 32, 64, 255, 256, 257, 511}) {
				if (unique > scheme.size()) continue;
				var container = new PalettedContainer<>(ids, ids.byId(0), scheme);
				for (int i = 0; i < scheme.size(); i++)
					container.set(i % side, i / (side * side), (i / side) % side, ids.byId(i < unique ? i : random.nextInt(unique)));
				var vanilla = container.pack(ids, scheme);
				@SuppressWarnings("unchecked") var data = (PalettedContainer.Data<String>)field.get(container);
				var packed = PalettePacking.pack(ids, scheme, data.storage(), data.palette());
				CoreChecks.check(vanilla.paletteEntries().equals(packed.paletteEntries()), "palette order " + unique);
				CoreChecks.check(Arrays.equals(words(vanilla), words(packed)), "storage " + unique);
				var restored = PalettedContainer.unpack(ids, scheme, PalettePacking.pack(ids, scheme, data.storage(), data.palette())).result().orElseThrow();
				for (int i = 0; i < scheme.size(); i++) {
					int x = i % side, y = i / (side * side), z = i / side % side;
					CoreChecks.check(restored.get(x, y, z) == container.get(x, y, z), "round trip " + unique);
				}
				checked++;
			}
		}
		System.out.println("Verified " + checked + " block and biome palettes against 1.20.1 order, storage and unpack");
	}
}
