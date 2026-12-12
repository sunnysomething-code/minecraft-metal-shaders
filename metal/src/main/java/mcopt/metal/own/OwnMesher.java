package mcopt.metal.own;

import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.function.Supplier;
import net.minecraft.client.renderer.ChunkBufferBuilderPack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.CompiledChunk;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher.RenderChunk.RebuildTask.CompileResults;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import mcopt.metal.shade.terrain.ShadeFluidLight;

/** Compact outputs for the target game's rebuild loop, including renderer-selected Fabric model layers. */
public final class OwnMesher {
	public static final String MODE = System.getProperty("mcopt.own.mesh", "false");
	/** Our quads are what the arena gets. */
	// (not under native shading: its material pass reads vanilla's vertices, OwnTerrain.storeMaterials)
	// -Dmcopt.own.mesh.shade=true: under native shading too: the block grid, the AO split and each quad's material
	// byte made by our mesher with the same rules as OwnIntCompilerMixin / OwnIntAoMixin / OwnTerrain.storeMaterials
	static final boolean SHADE = Boolean.getBoolean("mcopt.own.mesh.shade");
	public static final boolean ON = "true".equals(MODE) && OwnTerrain.COMPACT && (SHADE || !"native".equals(System.getProperty("mcopt.shade")));
	/** Vanilla meshes and stores as usual; our mesher runs beside it on the same region and every layer is compared. */
	public static final boolean VERIFY = "verify".equals(MODE);
	/** -Dmcopt.own.mesh.region=true: vanilla's renderers read the neighbourhood through OwnRegion's per-compile caches. */
	static final boolean REGION = Boolean.getBoolean("mcopt.own.mesh.region");
	/** -Dmcopt.own.mesh.hidden=true: count quads hidden behind a neighbour's full face (vanilla's cull criterion), logged every 5 s. */
	static final boolean HIDDEN = Boolean.getBoolean("mcopt.own.mesh.hidden");
	private static final long[] HIDDEN_TOTAL = new long[2], HIDDEN_COUNT = new long[2 * 7];
	private static long hiddenLog, hiddenControl;

	private static void countHidden(OwnQuads quads, RenderChunkRegion region, SectionPos sectionPos) {
		long[] out = new long[8];
		long[] all = new long[2], hid = new long[14];
		long control = 0;
		for (int l = 0; l < 2; l++) {
			java.util.Arrays.fill(out, 0);
			quads.layers[l].countHidden(region, sectionPos.minBlockX(), sectionPos.minBlockY(), sectionPos.minBlockZ(), out);
			all[l] = quads.layers[l].total();
			System.arraycopy(out, 0, hid, l * 7, 7);
			control += out[7];
		}
		synchronized (HIDDEN_TOTAL) {
			for (int l = 0; l < 2; l++) HIDDEN_TOTAL[l] += all[l];
			for (int i = 0; i < 14; i++) HIDDEN_COUNT[i] += hid[i];
			hiddenControl += control;
			long now = System.nanoTime();
			if (now > hiddenLog) {
				hiddenLog = now + 5_000_000_000L;
				System.out.printf("mcopt-own mesh hidden: solid %d of %d quads (+X %d -X %d +Y %d -Y %d +Z %d -Z %d), cutout %d of %d (+X %d -X %d +Y %d -Y %d +Z %d -Z %d)%n",
					HIDDEN_COUNT[0], HIDDEN_TOTAL[0], HIDDEN_COUNT[1], HIDDEN_COUNT[2], HIDDEN_COUNT[3], HIDDEN_COUNT[4], HIDDEN_COUNT[5], HIDDEN_COUNT[6],
					HIDDEN_COUNT[7], HIDDEN_TOTAL[1], HIDDEN_COUNT[8], HIDDEN_COUNT[9], HIDDEN_COUNT[10], HIDDEN_COUNT[11], HIDDEN_COUNT[12], HIDDEN_COUNT[13]);
				System.out.println("mcopt-own mesh hidden: control (same boundary test, open neighbour): " + hiddenControl + " quads");
			}
		}
	}

	static {
		if (("true".equals(MODE) || VERIFY) && !OwnTerrain.COMPACT) System.out.println("mcopt-own mesh: needs -Dmcopt.own.compact=true, off");
		if (ON || VERIFY) System.out.println("mcopt-own mesh: " + MODE);
	}

	private OwnMesher() {
	}


	private static final ThreadLocal<OwnMesher> LOCAL = ThreadLocal.withInitial(OwnMesher::new);
	private final OwnQuads quads = OwnQuads.peek();
	private boolean plant;
	private TerrainQuadBuilder solid = builder(0);
	private TerrainQuadBuilder plain = builder(2);
	private TerrainQuadBuilder cutout = builder(1);

	// The original Metal pass has one alpha-tested bucket. Separate builders may be open
	// concurrently, and hasBlocks must still report the layer that supplied each quad.
	private TerrainQuadBuilder builder(int source) {
		return new TerrainQuadBuilder((bytes, offset) -> {
			int layer = source == 0 && plant ? 1 : source;
			quads.layerMask |= 1 << layer;
			quads.put(layer == 0 ? 0 : 1, bytes, offset);
		}, VERIFY) {
			@Override
			public void putBulkData(com.mojang.blaze3d.vertex.PoseStack.Pose pose, net.minecraft.client.renderer.block.model.BakedQuad quad,
					float[] light, float r, float g, float b, int[] uv2, int overlay, boolean readColor) {
				if (OwnQrec.ON || OwnQrStat.ON) {
					int tint = 0xff000000 | Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255);
					// OwnQrec checks against the emitted bytes before accepting any hint.
					quads.hint(grey(light[0]), grey(light[1]), grey(light[2]), grey(light[3]), tint);
				}
				super.putBulkData(pose, quad, light, r, g, b, uv2, overlay, readColor);
			}

			private int grey(float light) { return 0xff000000 | (int)(light * 255) * 0x010101; }
		};
	}
	private ChunkBufferBuilderPack pack;
	private ShadeFluidLight water;
	private OwnVisGraph graph;
	private RenderChunkRegion region;
	private static final boolean PLANT_CUTOUT = mcopt.metal.shade.Shade.ENABLED && !"false".equals(System.getProperty("mcopt.shade.foliage.cutoutPlants"));

	public static void block(net.minecraft.world.level.block.state.BlockState state) {
		OwnMesher m = LOCAL.get();
		if (m.pack == null) return;
		if (OwnGridStat.ON || OwnQrStat.ON) OwnGridStat.block(state, m.quads);
		m.plant = ON && PLANT_CUTOUT && mcopt.metal.shade.ShadeFoliage.rootedPlant(state);
	}

	public static boolean active(Object level) { return LOCAL.get().region == level; }

	public static void opaque(net.minecraft.client.renderer.chunk.VisGraph vanilla, BlockPos pos) {
		OwnVisGraph graph = LOCAL.get().graph;
		if (graph != null) graph.setOpaque(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
		if (graph == null || VERIFY) vanilla.setOpaque(pos);
	}

	public static net.minecraft.client.renderer.chunk.VisibilitySet resolve(net.minecraft.client.renderer.chunk.VisGraph vanilla) {
		OwnVisGraph graph = LOCAL.get().graph;
		if (graph == null) return vanilla.resolve();
		var result = graph.resolve();
		if (!VERIFY) return result;
		var reference = vanilla.resolve();
		OwnMeshVerify.visibility(result, reference);
		return reference;
	}

	public static BufferBuilder builder(ChunkBufferBuilderPack pack, RenderType layer, BufferBuilder original) {
		OwnMesher mesher = LOCAL.get();
		if (mesher.pack != pack) return original;
		if (layer == RenderType.solid()) return mesher.solid;
		if (ON && layer == RenderType.cutout()) return mesher.plain;
		if (layer == RenderType.cutoutMipped()) return mesher.cutout;
		return original;
	}

	public static ShadeFluidLight water() { return LOCAL.get().water; }

	public static CompileResults capture(ChunkBufferBuilderPack pack, RenderChunkRegion region, BlockPos origin, Supplier<CompileResults> compile,
		java.util.function.Consumer<OwnQuads> captured) {
		OwnMesher m = LOCAL.get();
		m.quads.reset();
		if (m.solid.building()) m.solid = m.builder(0);
		if (m.cutout.building()) m.cutout = m.builder(1);
		if (m.plain.building()) m.plain = m.builder(2);
		OwnRegion cache = REGION ? OwnRegion.of(region, origin) : null;
		m.pack = pack;
		m.region = region;
		m.graph = OwnVisGraph.ON || VERIFY ? OwnVisGraph.get() : null;
		try {
			if (ShadeFluidLight.ON) m.water = new ShadeFluidLight(cache == null ? region : cache, origin);
			CompileResults compiled = compile.get();
			SectionPos section = SectionPos.of(origin);
			if (VERIFY) OwnMeshVerify.check(section, compiled);
			if (HIDDEN) countHidden(m.quads, region, section);
			if (OwnMergeStat.ON) OwnMergeStat.count(m.quads);
			if (OwnTieGroups.ON) m.quads.groups = OwnTieGroups.build(m.quads, OwnTerrain.RUN);
			if (ON) captured.accept(m.quads);
			return compiled;
		} finally {
			m.pack = null;
			m.graph = null;
			m.region = null;
			m.plant = false;
			m.water = null;
			if (cache != null) cache.release();
		}
	}

	public static void store(OwnTerrain terrain, CompiledChunk compiled, OwnQuads quads) {
		for (int i = 0; i < 2; i++) {
			if (quads.layers[i].total() == 0) continue;
			RenderType layer = i == 0 ? RenderType.solid() : RenderType.cutoutMipped();
			terrain.storeQuads(compiled, layer, quads.layers[i]);
			if ((quads.layerMask & 1 << i) != 0) compiled.hasBlocks.add(layer);
		}
		if ((quads.layerMask & 4) != 0) compiled.hasBlocks.add(RenderType.cutout());
		terrain.storeTieGroups(compiled, quads.groups());
	}
}
