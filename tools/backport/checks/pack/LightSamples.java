// SPDX-License-Identifier: Apache-2.0
package probe;

import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

/** Compare returned mod light against a fresh vanilla lookup in the exact same view.
 * Enabled only for bounded samples around the disposable rotating log and bearing. */
public final class LightSamples {
	private static final Map<String, Integer> cells = new TreeMap<>();
	private static int ticks, samples, zeros, differences;

	public static void start() {
		cells.clear();
		samples = zeros = differences = 0;
		ticks = 32;
	}

	public static void record(String source, BlockAndTintGetter view, float x, float y, float z, int actual) {
		if (ticks <= 0 || !com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) return;
		var pos = BlockPos.containing(x, y, z);
		int vanilla = LevelRenderer.getLightColor(view, pos);
		if (actual == 0) zeros++;
		if (vanilla != actual) differences++;
		samples++;
		var key = source + " " + view.getClass().getSimpleName() + " " + pos.toShortString()
			+ " " + view.getBlockState(pos).getBlock() + " " + Integer.toHexString(actual) + "/" + Integer.toHexString(vanilla);
		if (cells.size() < 64 || cells.containsKey(key)) cells.merge(key, 1, Integer::sum);
	}

	public static void tick() {
		if (ticks == 0 || --ticks != 0) return;
		cells.forEach((key, n) -> System.out.println("PROBE light cell " + key + " x" + n));
		System.out.println("PROBE light samples=" + samples + " zero=" + zeros + " mismatch=" + differences);
	}
}
