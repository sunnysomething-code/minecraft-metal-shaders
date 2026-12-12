package mcopt.metal.own;

import java.util.BitSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Section-local AO and directional shade, using the shape weights computed by 1.20.1. */
public final class OwnBlockRenderer {
	public static final boolean ON = Boolean.getBoolean("mcopt.own.mesh.ao");
	private OwnBlockRenderer() {}

	private static final Direction[] DIRECTIONS = Direction.values();
	// SizeInfo indices: DOWN 0, UP 1, NORTH 2, SOUTH 3, WEST 4, EAST 5, FLIP_DOWN 6, FLIP_UP 7, FLIP_NORTH 8, FLIP_SOUTH 9, FLIP_WEST 10, FLIP_EAST 11
	private static final Direction[][] CORNERS = {
		{Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH},
		{Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH},
		{Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST},
		{Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP},
		{Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH},
		{Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH},
	};
	/** [facing][vertex 0..3][8 SizeInfo indices]; doNonCubicWeight is true for every facing. */
	private static final int[][][] WEIGHTS = {
		{{10, 3, 10, 9, 4, 9, 4, 3}, {10, 2, 10, 8, 4, 8, 4, 2}, {11, 2, 11, 8, 5, 8, 5, 2}, {11, 3, 11, 9, 5, 9, 5, 3}},
		{{5, 3, 5, 9, 11, 9, 11, 3}, {5, 2, 5, 8, 11, 8, 11, 2}, {4, 2, 4, 8, 10, 8, 10, 2}, {4, 3, 4, 9, 10, 9, 10, 3}},
		{{1, 10, 1, 4, 7, 4, 7, 10}, {1, 11, 1, 5, 7, 5, 7, 11}, {0, 11, 0, 5, 6, 5, 6, 11}, {0, 10, 0, 4, 6, 4, 6, 10}},
		{{1, 10, 7, 10, 7, 4, 1, 4}, {0, 10, 6, 10, 6, 4, 0, 4}, {0, 11, 6, 11, 6, 5, 0, 5}, {1, 11, 7, 11, 7, 5, 1, 5}},
		{{1, 3, 1, 9, 7, 9, 7, 3}, {1, 2, 1, 8, 7, 8, 7, 2}, {0, 2, 0, 8, 6, 8, 6, 2}, {0, 3, 0, 9, 6, 9, 6, 3}},
		{{6, 3, 6, 9, 0, 9, 0, 3}, {6, 2, 6, 8, 0, 8, 0, 2}, {7, 2, 7, 8, 1, 8, 1, 2}, {7, 3, 7, 9, 1, 9, 1, 3}},
	};
	private static final int[][] REMAP = {{0, 1, 2, 3}, {2, 3, 0, 1}, {3, 0, 1, 2}, {0, 1, 2, 3}, {3, 0, 1, 2}, {1, 2, 3, 0}};
	private static final int[][] CX = new int[6][4], CY = new int[6][4], CZ = new int[6][4];

	static {
		for (int f = 0; f < 6; f++) {
			for (int k = 0; k < 4; k++) {
				CX[f][k] = CORNERS[f][k].getStepX();
				CY[f][k] = CORNERS[f][k].getStepY();
				CZ[f][k] = CORNERS[f][k].getStepZ();
			}
		}
	}

	private static int blend(int a, int b, int c, int center) {
		if (a == 0) a = center;
		if (b == 0) b = center;
		if (c == 0) c = center;
		return (a + b + c + center) >> 2 & 0xff00ff;
	}

	private static int weighted(int a, int b, int c, int d, float w, float x, float y, float z) {
		int sky = (int)((a >>> 16 & 255) * w + (b >>> 16 & 255) * x + (c >>> 16 & 255) * y + (d >>> 16 & 255) * z);
		int block = (int)((a & 255) * w + (b & 255) * x + (c & 255) * y + (d & 255) * z);
		return (sky & 255) << 16 | (block & 255);
	}

	public static void calculate(OwnRegion level, BlockState state, BlockPos pos, Direction direction, float[] shape,
		BitSet flags, boolean shade, float[] brightness, int[] lightmap) {
		int px = pos.getX(), py = pos.getY(), pz = pos.getZ();
		boolean cubic = flags.get(0);
		int f = direction.ordinal();
		int dx = direction.getStepX(), dy = direction.getStepY(), dz = direction.getStepZ();
		int bx = cubic ? px + dx : px, by = cubic ? py + dy : py, bz = cubic ? pz + dz : pz;
		int[] cx = CX[f], cy = CY[f], cz = CZ[f];
		int x0 = bx + cx[0], y0 = by + cy[0], z0 = bz + cz[0];
		int light0 = aoL(level, x0, y0, z0);
		float shade0 = aoS(level, x0, y0, z0);
		int x1 = bx + cx[1], y1 = by + cy[1], z1 = bz + cz[1];
		int light1 = aoL(level, x1, y1, z1);
		float shade1 = aoS(level, x1, y1, z1);
		int x2 = bx + cx[2], y2 = by + cy[2], z2 = bz + cz[2];
		int light2 = aoL(level, x2, y2, z2);
		float shade2 = aoS(level, x2, y2, z2);
		int x3 = bx + cx[3], y3 = by + cy[3], z3 = bz + cz[3];
		int light3 = aoL(level, x3, y3, z3);
		float shade3 = aoS(level, x3, y3, z3);
		boolean lightPermeable0 = aoP(level, x0 + dx, y0 + dy, z0 + dz);
		boolean lightPermeable1 = aoP(level, x1 + dx, y1 + dy, z1 + dz);
		boolean lightPermeable2 = aoP(level, x2 + dx, y2 + dy, z2 + dz);
		boolean lightPermeable3 = aoP(level, x3 + dx, y3 + dy, z3 + dz);
		float shadeCorner02;
		int lightCorner02;
		if (!lightPermeable2 && !lightPermeable0) {
			shadeCorner02 = shade0;
			lightCorner02 = light0;
		} else {
			int x = x0 + cx[2], y = y0 + cy[2], z = z0 + cz[2];
			shadeCorner02 = aoS(level, x, y, z);
			lightCorner02 = aoL(level, x, y, z);
		}
		float shadeCorner03;
		int lightCorner03;
		if (!lightPermeable3 && !lightPermeable0) {
			shadeCorner03 = shade0;
			lightCorner03 = light0;
		} else {
			int x = x0 + cx[3], y = y0 + cy[3], z = z0 + cz[3];
			shadeCorner03 = aoS(level, x, y, z);
			lightCorner03 = aoL(level, x, y, z);
		}
		float shadeCorner12;
		int lightCorner12;
		if (!lightPermeable2 && !lightPermeable1) {
			shadeCorner12 = shade0;
			lightCorner12 = light0;
		} else {
			int x = x1 + cx[2], y = y1 + cy[2], z = z1 + cz[2];
			shadeCorner12 = aoS(level, x, y, z);
			lightCorner12 = aoL(level, x, y, z);
		}
		float shadeCorner13;
		int lightCorner13;
		if (!lightPermeable3 && !lightPermeable1) {
			shadeCorner13 = shade0;
			lightCorner13 = light0;
		} else {
			int x = x1 + cx[3], y = y1 + cy[3], z = z1 + cz[3];
			shadeCorner13 = aoS(level, x, y, z);
			lightCorner13 = aoL(level, x, y, z);
		}
		// the centre block's state is the state at the centre position (the block loop reads it there)
		int lightCenter = level.lightAt(state, px, py, pz);
		BlockState nextState = level.stateAt(px + dx, py + dy, pz + dz);
		if (cubic || !level.solidAt(nextState, px + dx, py + dy, pz + dz)) lightCenter = aoL(level, px + dx, py + dy, pz + dz);
		float shadeCenter = cubic ? aoS(level, bx, by, bz) : aoS(level, px, py, pz);
		int[] remap = REMAP[f];
		if (flags.get(1)) {
			float[] s = shape;
			int[][] w = WEIGHTS[f];
			float tempShade1 = (shade3 + shade0 + shadeCorner03 + shadeCenter) * 0.25F;
			float tempShade2 = (shade2 + shade0 + shadeCorner02 + shadeCenter) * 0.25F;
			float tempShade3 = (shade2 + shade1 + shadeCorner12 + shadeCenter) * 0.25F;
			float tempShade4 = (shade3 + shade1 + shadeCorner13 + shadeCenter) * 0.25F;
			int tc1 = blend(light3, light0, lightCorner03, lightCenter);
			int tc2 = blend(light2, light0, lightCorner02, lightCenter);
			int tc3 = blend(light2, light1, lightCorner12, lightCenter);
			int tc4 = blend(light3, light1, lightCorner13, lightCenter);
			for (int v = 0; v < 4; v++) {
				int[] wv = w[v];
				float w01 = s[wv[0]] * s[wv[1]], w23 = s[wv[2]] * s[wv[3]], w45 = s[wv[4]] * s[wv[5]], w67 = s[wv[6]] * s[wv[7]];
				brightness[remap[v]] = tempShade1 * w01 + tempShade2 * w23 + tempShade3 * w45 + tempShade4 * w67;
				lightmap[remap[v]] = weighted(tc1, tc2, tc3, tc4, w01, w23, w45, w67);
			}
		} else {
			float lightLevel1 = (shade3 + shade0 + shadeCorner03 + shadeCenter) * 0.25F;
			float lightLevel2 = (shade2 + shade0 + shadeCorner02 + shadeCenter) * 0.25F;
			float lightLevel3 = (shade2 + shade1 + shadeCorner12 + shadeCenter) * 0.25F;
			float lightLevel4 = (shade3 + shade1 + shadeCorner13 + shadeCenter) * 0.25F;
			lightmap[remap[0]] = blend(light3, light0, lightCorner03, lightCenter);
			lightmap[remap[1]] = blend(light2, light0, lightCorner02, lightCenter);
			lightmap[remap[2]] = blend(light2, light1, lightCorner12, lightCenter);
			lightmap[remap[3]] = blend(light3, light1, lightCorner13, lightCenter);
			brightness[remap[0]] = lightLevel1;
			brightness[remap[1]] = lightLevel2;
			brightness[remap[2]] = lightLevel3;
			brightness[remap[3]] = lightLevel4;
		}
		float scale = level.getShade(direction, shade);
		for (int i = 0; i < 4; i++) brightness[i] *= scale;
	}

	private static int aoL(OwnRegion level, int x, int y, int z) {
		int i = OwnRegion.AOCACHE ? level.aoIndex(x, y, z) : -1;
		return i >= 0 ? level.aoLight(i, x, y, z) : level.lightAt(level.stateAt(x, y, z), x, y, z);
	}

	private static float aoS(OwnRegion level, int x, int y, int z) {
		int i = OwnRegion.AOCACHE ? level.aoIndex(x, y, z) : -1;
		return i >= 0 ? level.aoShade(i, x, y, z) : level.shadeAt(level.stateAt(x, y, z), x, y, z);
	}

	private static boolean aoP(OwnRegion level, int x, int y, int z) {
		int i = OwnRegion.AOCACHE ? level.aoIndex(x, y, z) : -1;
		return i >= 0 ? level.aoPerm(i, x, y, z) : level.lightPermeable(x, y, z);
	}
}
