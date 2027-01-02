/*
 * Copyright 2026 mcopt-shade contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package mcopt.metal.shade.water;

import java.util.Arrays;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/**
 * The game-typed half of the water module's per-frame update (ShadeWater stays free of game types): where the water
 * sprites sit in the block atlas (so the shader recognizes water exactly, every face of it, instead of guessing from the
 * vertex colour) and, under water, how far above the eye the surface is. Called from ShadeFrameUpdater.update.
 */
public final class WaterFrame {
	private static final float[] STILL = new float[4], FLOW = new float[4];

	private static boolean nearSurface;

	/** The near plane may slice through this water column. Updated before shaded terrain on the render thread. */
	public static boolean nearSurface() {
		return nearSurface;
	}

	private WaterFrame() {
	}

	public static void update(long ctx, ClientLevel level, double camX, double camY, double camZ, boolean underwater, float wetness) {
		updateRects();
		WaterFlowScan.update(level, camX, camY, camZ); // (FT2.11) moving water near: the translucent terrain's variant with its look
		WaterOpenScan.update(level, camX, camZ); // (2026-11-02, S2) where the swell belongs (only while it is on)
		float surface = underwater && level != null ? surfaceAbove(level, camX, camY, camZ) : 0f;
		// Include either side of the crossing and the oblique corners of the 0.05-block near plane.
		nearSurface = level != null && (underwater ? surface < 0.15f : justAboveWater(level, camX, camY, camZ));
		ShadeWaterPano.prepare(underwater, surface);
		ShadeWater.frame(ctx, STILL, FLOW, surface, wetness);
	}

	/** The water sprites' atlas rectangles as last found (still u0 v0 u1 v1, flowing u0 v0 u1 v1; zeros when unknown): M3 coloured shadows. */
	public static void rects(float[] out) {
		System.arraycopy(STILL, 0, out, 0, 4);
		System.arraycopy(FLOW, 0, out, 4, 4);
	}

	private static void updateRects() {
		try {
			var handler = FluidRenderHandlerRegistry.INSTANCE.get(Fluids.WATER);
			if (handler != null) {
				// No particular block is being drawn here: ask for the handler's default water sprites.
				var sprites = handler.getFluidSprites(null, null, Fluids.WATER.defaultFluidState());
				if (sprites != null && sprites.length >= 2 && sprites[0] != null && sprites[1] != null) {
					rect(sprites[0], STILL);
					rect(sprites[1], FLOW);
					return;
				}
			}
		} catch (RuntimeException e) {
			// A reload may temporarily make sprites unavailable.
		}
		Arrays.fill(STILL, 0f);
		Arrays.fill(FLOW, 0f);
	}

	private static void rect(TextureAtlasSprite s, float[] out) {
		out[0] = s.getU0();
		out[1] = s.getV0();
		out[2] = s.getU1();
		out[3] = s.getV1();
	}

	private static boolean justAboveWater(ClientLevel level, double x, double y, double z) {
		BlockPos pos = BlockPos.containing(x, y - 0.15, z);
		FluidState fluid = level.getFluidState(pos);
		return fluid.getType().isSame(Fluids.WATER) && pos.getY() + fluid.getHeight(level, pos) >= y - 0.15;
	}

	/** Camera-relative height of the water surface above the eye (up to 32 blocks), scanning the column upward. */
	private static float surfaceAbove(ClientLevel level, double x, double y, double z) {
		BlockPos.MutableBlockPos pos = BlockPos.containing(x, y, z).mutable();
		float top = (float) y;
		for (int i = 0; i < 32; i++) {
			FluidState fluid = level.getFluidState(pos);
			if (!fluid.getType().isSame(Fluids.WATER)) break;
			top = pos.getY() + fluid.getHeight(level, pos);
			pos.move(0, 1, 0);
		}
		return (float) (top - y);
	}
}
