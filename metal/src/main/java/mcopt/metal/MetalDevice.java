package mcopt.metal;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.function.Supplier;
import mcopt.metal.blaze.MetalSubmission;
import org.jspecify.annotations.Nullable;

/** The scene renderer's resource factory for the Metal device and submission owned by the GLFW backend. */
final class MetalDevice {
	/**
	 * Sodium grows its terrain geometry in arenas of up to 256 MiB, created the moment a region no longer fits (flight 5.34 s:
	 * 179 MB). A fresh buffer's memory is found and wired in the submission of the first command buffer using it, the whole
	 * buffer at once, and when free memory is short the kernel compresses other memory first: 36-45 ms of one frame on the mini
	 * with a 4 GiB heap. So one arena of this size (and the two culling caches MetalTerrain adds per arena) is kept provisioned
	 * ahead of need, off the render thread (Native.poolAdd), and handed to the next arena request it can hold, with its full
	 * size: Sodium sizes the arena from buffer.size(). Costs its size in memory while it waits. 0 turns it off.
	 */
	private static final long ARENA_RESERVE = Long.getLong("mcopt.metal.arenaReserve", 256L << 20);
	/** Wiring costs about 0.03 ms per MiB with memory free and 0.2-0.25 ms per MiB when short: only big arenas stall a frame. */
	private static final long ARENA_RESERVE_MIN = 64L << 20;
	/** A provisioned arena waits in the pool (at most one at a time). */
	private boolean arenaReserved;
	private final long ctx;
	private final MetalEncoder encoder;

	MetalDevice(MetalSubmission frames) {
		this.ctx = frames.context();
		this.encoder = new MetalEncoder(frames);
		// -Dmcopt.metal.cbdiag=MS: stall diagnostics on stderr (big buffer allocations, slow command buffers); see mcmetal.m.
		String diag = System.getProperty("mcopt.metal.cbdiag");
		if (diag != null) Native.diagEnable(Double.parseDouble(diag));
		// -Dmcopt.metal.gpuCount[=PATH]: measurement only, per render encoder and debug group: samples passing depth (visibility
		// counts), draws and primitives per pipeline, one JSON line each to PATH (true: gpucount.jsonl in the game dir); see mcmetal.m.
		// -Dmcopt.metal.gpuCount.every=N: only every Nth frame (the frames between run as without the flag).
		// -Dmcopt.metal.gpuCount.groups=false: one visibility slot per encoder (no new slot at debug groups).
		if (MetalPipeline.GPU_COUNT) Native.gpuCountEnable(MetalPipeline.GPU_COUNT_PATH, Integer.getInteger("mcopt.metal.gpuCount.every", 1),
			!"false".equals(System.getProperty("mcopt.metal.gpuCount.groups")));
		// (1.1.1) -Dmcopt.shade.mathMode=fast|relaxed|safe: the float math mode every MSL library compiles with (mc_math_mode);
		// fast unless set. relaxed honors Inf and NaN (a test for artifacts a new compiler's fast math might bring)
		String math = System.getProperty("mcopt.shade.mathMode");
		if (math != null && !math.equals("fast")) {
			Native.mathMode(math.equals("safe") ? 0 : 1);
			System.out.println("[mcopt] metal: shaders compile with " + (math.equals("safe") ? "safe" : "relaxed") + " math");
		}
		if (mcopt.metal.cpu.Cpu.PASS || mcopt.metal.cpu.Cpu.CMD_AHEAD) Native.cpuFlags(mcopt.metal.cpu.Cpu.nativeFlags(mcopt.metal.cpu.Cpu.PASS)); // opt-in: see mc_cpu_flags
		// mcopt-shade: shader compiles off the render thread and several at once (prewarm variants, shade's warm-up)
		if (mcopt.metal.shade.Shade.ENABLED) mcopt.metal.shade.ShadeCompile.start(this.ctx);
	}

	/** Queues an ARENA_RESERVE arena for provisioning, and with culling on the two caches MetalTerrain.ArenaCache adds for it. */
	private boolean reserveArena(int delayMs) {
		if (!Native.poolAdd(this.ctx, ARENA_RESERVE, delayMs)) return false;
		if (MetalTerrain.OCC) {
			// ArenaCache's bounds and boxes: 8 bytes per quad slot, a slot being 4 vertices of 20 bytes (+2 slots). If this drifts
			// from MetalTerrain the pool just doesn't match them (it hands out buffers at most a quarter bigger than asked for).
			long cache = (ARENA_RESERVE / 80 + 2) * 8;
			for (int i = 0; i < 2; i++) Native.poolAdd(this.ctx, cache, delayMs);
		}
		return true;
	}

	// The 1.20.1 GLFW entry point owns the surface (MetalBackend).

	MetalEncoder encoder() {
		return this.encoder;
	}

	public MetalSampler createSampler(MetalConst.Address u, MetalConst.Address v, MetalConst.Filter min, MetalConst.Filter mag, int maxAnisotropy, OptionalDouble maxLod) {
		return MetalSampler.create(this.encoder, u, v, min, mag, maxAnisotropy, maxLod);
	}

	/**
	 * -Dmcopt.metal.residentAnim: sprite animation frame textures kept in a residency set the queue carries. Each frame is a small texture
	 * drawn into its atlas only on the ticks that need it; between those uses its pages go idle and the system compresses them, and the
	 * first pass of the next tick that samples them waits while they come back (on the base chips ~0.4-0.6 ms of GPU in the blocks atlas's
	 * mip-0 animation pass, the same draws ~10 us on the mips after it). Resident, they stay wired. Pure residency: nothing drawn changes.
	 */


	public MetalTexture createTexture(@Nullable String label, int usage, MetalFormat format, int width, int height, int layers, int mips) {
		// The occlusion pyramid and shader effects both sample the scene depth.
		if (MetalTerrain.OCC && format == MetalFormat.D32_FLOAT) usage |= MetalTexture.USAGE_TEXTURE_BINDING;
		MetalTexture texture = MetalTexture.create(encoder, label == null ? "" : label, format, width, height, layers, mips, usage,
			mcopt.metal.own.AnimCopy.creatingAnimatedAtlas);
		if (ResidentAnim.creating) texture.makeResident();
		return texture;
	}

	public MetalTexture.View createTextureView(MetalTexture texture, int baseMip, int mips) {
		return texture.view(baseMip, mips);
	}

	public MetalBuffer createBuffer(@Nullable Supplier<String> label, int usage, long size) {
		MetalEvents.Operation event = MetalEvents.begin("allocate", -1, size);
		// Sodium's ArenaAggregator names every geometry and index arena this way.
		boolean arena = label != null && "Arena buffer".equals(label.get());
		MetalBuffer buffer;
		try {
			long handle = 0, actual = size;
			if (arena && ARENA_RESERVE > 0 && size >= ARENA_RESERVE_MIN) {
				// At most twice what was asked for: Sodium fills an arena over time, a much bigger one would mostly sit empty.
				if (size <= ARENA_RESERVE && size * 2 >= ARENA_RESERVE) handle = Native.poolTake(size, ARENA_RESERVE);
				if (handle != 0) {
					actual = Native.bufferLength(handle);
					this.arenaReserved = false;
				}
				// The next one a second later: provisioning takes memory, and this frame is already finding some for the arena's use.
				if (!this.arenaReserved) this.arenaReserved = this.reserveArena(handle != 0 ? 1000 : 0);
			}
			buffer = new MetalBuffer(this.encoder, handle != 0 ? handle : MetalBuffer.allocate(this.ctx, size), usage, actual);
		} finally {
			MetalEvents.end(event);
		}
		buffer.arena = MetalTerrain.OCC && arena;
		if (buffer.arena) MetalEvents.arenaTransfer("allocate", size, 0, size);
		return buffer;
	}

	public MetalBuffer createBuffer(@Nullable Supplier<String> label, int usage, ByteBuffer data) {
		return MetalBuffer.upload(this.encoder, usage, data);
	}

	/** The animation frame textures kept resident so far (count, bytes). */
	public static long[] residentAnimation() {
		return MetalTexture.residentAnimation();
	}
}
