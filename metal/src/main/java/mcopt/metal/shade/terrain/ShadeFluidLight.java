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
package mcopt.metal.shade.terrain;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
import mcopt.metal.own.TerrainVertexLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;

/**
 * (1.2.4, GitHub issue #9) Smooth light on water faces. Vanilla's LiquidBlockRenderer gives every face of a water block one light
 * value (max of the block and the one above it), so a lake lit by torches shows one flat square per block, a step of a whole
 * light level from each to the next; the shade's torch light makes those steps plain to see. Sodium (the terrain until 1.1)
 * lit fluids per corner, which 1.2's move to mcopt's own terrain lost. Here each vertex gets the average, over the four block
 * columns around its corner, of vanilla's own value for that column (max of the two blocks on either side of the vertex's
 * height): the same light as vanilla in an even field, blended across block edges, and the same value for every face that
 * shares the corner (tops, the sides of falls, bottoms), so they meet without seams. A column with both blocks opaque (a
 * solid shore) has no light of its own and is left out. Only water (lava lights itself) and only with the native shading
 * (mcopt.shade.fluidLight=false: vanilla's flat light); OwnMesher wraps its fluid output with it per compile.
 */
public final class ShadeFluidLight implements VertexConsumer {
	public static final boolean ON = mcopt.metal.shade.Shade.ENABLED && !"false".equals(System.getProperty("mcopt.shade.fluidLight"));

	private final BlockAndTintGetter level;
	private final int ox, oy, oz;
	private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
	private VertexConsumer out;
	private int x, y, z;
	/** The last corners and their light: a top face is sent twice (its back face for the view from below) with the same corners. */
	private final long[] keys = new long[8];
	private final int[] values = new int[8];
	private int next;
	/**
	 * (1.2.5) Each block's light (or OPAQUE) as read, for the 18^3 blocks a section's corners can reach (the section and 1 around):
	 * a block is shared by up to 8 corners, so it is read once per compile. Made on the first water vertex (no water, no array).
	 */
	private int[] samples;
	private static final int UNREAD = Integer.MIN_VALUE, OPAQUE = -1, SPAN = 18;

	public ShadeFluidLight(BlockAndTintGetter level, BlockPos origin) {
		this.level = level;
		this.ox = origin.getX();
		this.oy = origin.getY();
		this.oz = origin.getZ();
		java.util.Arrays.fill(this.keys, Long.MIN_VALUE);
	}

	/** Attach the next water draw's consumer. One wrapper shares its light cache across a section compile. */
	public VertexConsumer wrap(VertexConsumer out) {
		this.out = out;
		return this;
	}

	/** The smooth light at the block corner nearest to a vertex, or vanilla's when no column has light. */
	private int corner(int flat) {
		int cx = this.x, cy = this.y, cz = this.z;
		if (cx < this.ox || cx > this.ox + 16 || cy < this.oy || cy > this.oy + 16 || cz < this.oz || cz > this.oz + 16) return flat;
		long key = ((long) cx & 0x3FFFFFF) << 38 | ((long) cy & 0xFFF) << 26 | (long) cz & 0x3FFFFFF;
		for (int i = 0; i < 8; i++) if (this.keys[i] == key) return this.values[i];
		int block = 0, sky = 0, n = 0;
		for (int dz = -1; dz <= 0; dz++) {
			for (int dx = -1; dx <= 0; dx++) {
				int lo = this.sample(cx + dx, cy - 1, cz + dz), hi = this.sample(cx + dx, cy, cz + dz);
				if (lo < 0 && hi < 0) continue;
				block += Math.max(lo < 0 ? 0 : TerrainVertexLayout.blockUv(lo), hi < 0 ? 0 : TerrainVertexLayout.blockUv(hi));
				sky += Math.max(lo < 0 ? 0 : TerrainVertexLayout.skyUv(lo), hi < 0 ? 0 : TerrainVertexLayout.skyUv(hi));
				n++;
			}
		}
		if (n == 0) return flat;
		// The two 16-bit UV2 coordinates store light in sixteenths of a level.
		int value = (block + n / 2) / n | ((sky + n / 2) / n << 16);
		this.keys[this.next] = key;
		this.values[this.next] = value;
		this.next = (this.next + 1) & 7;
		return value;
	}

	/** Vanilla's light coords of a block, or -1 for an opaque one (no light inside). */
	private int sample(int x, int y, int z) {
		int i = (x - this.ox + 1) + SPAN * ((y - this.oy + 1) + SPAN * (z - this.oz + 1));
		int[] cache = this.samples;
		if (cache == null) {
			cache = this.samples = new int[SPAN * SPAN * SPAN];
			java.util.Arrays.fill(cache, UNREAD);
		}
		int v = cache[i];
		if (v != UNREAD) return v;
		BlockPos p = this.cursor.set(x, y, z);
		net.minecraft.world.level.block.state.BlockState state = this.level.getBlockState(p);
		v = state.isSolidRender(this.level, p) ? OPAQUE : LevelRenderer.getLightColor(this.level, state, p);
		cache[i] = v;
		return v;
	}

	@Override
	public VertexConsumer vertex(double x, double y, double z) {
		this.x = this.ox + (int) Math.round(x);
		this.y = this.oy + (int) Math.round(y);
		this.z = this.oz + (int) Math.round(z);
		this.out.vertex(x, y, z);
		return this;
	}

	@Override
	public VertexConsumer color(int r, int g, int b, int a) {
		this.out.color(r, g, b, a);
		return this;
	}

	@Override
	public VertexConsumer uv(float u, float v) {
		this.out.uv(u, v);
		return this;
	}

	@Override
	public VertexConsumer overlayCoords(int u, int v) {
		this.out.overlayCoords(u, v);
		return this;
	}

	@Override
	public VertexConsumer uv2(int u, int v) {
		this.out.uv2(this.corner(u | v << 16));
		return this;
	}

	@Override
	public VertexConsumer normal(float x, float y, float z) {
		this.out.normal(x, y, z);
		return this;
	}

	@Override
	public void endVertex() {
		this.out.endVertex();
	}

	@Override
	public void defaultColor(int r, int g, int b, int a) {
		this.out.defaultColor(r, g, b, a);
	}

	@Override
	public void unsetDefaultColor() {
		this.out.unsetDefaultColor();
	}
}
