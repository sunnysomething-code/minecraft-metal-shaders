package mcopt.metal;

import static mcopt.metal.bindings.MetalLibrary.bind;

import java.lang.invoke.MethodHandle;


/**
 * Typed Java 17 calls into libmcmetal.dylib. Metal objects and native addresses cross as longs on ARM64.
 */
public final class Native {

	private static final MethodHandle CREATE = bind("mc_create", long.class, long.class, int.class, long.class, int.class);
	private static final MethodHandle MAX_BUFFER_LENGTH = bind("mc_max_buffer_length", long.class, long.class);
	private static final MethodHandle RELEASE = bind("mc_release", void.class, long.class);
	private static final MethodHandle BUFFER_NEW = bind("mc_buffer_new", long.class, long.class, long.class);
	private static final MethodHandle BUFFER_PRIVATE = bind("mc_buffer_private", long.class, long.class, long.class, long.class);
	private static final MethodHandle BUFFER_CONTENTS = bind("mc_buffer_contents", long.class, long.class);
	private static final MethodHandle TEXTURE_NEW = bind("mc_texture_new", long.class, long.class, int.class, int.class, int.class, int.class, int.class, int.class, int.class);
	private static final MethodHandle TEXTURE_VIEW = bind("mc_texture_view", long.class, long.class, int.class, int.class);
	private static final MethodHandle TEXTURE_BUFFER = bind("mc_texture_buffer", long.class, long.class, long.class, int.class, long.class, long.class, int.class);
	private static final MethodHandle TEXTURE_BUFFER_ALIGNMENT = bind("mc_texture_buffer_alignment", long.class, long.class, int.class);
	private static final MethodHandle SAMPLER_NEW = bind("mc_sampler_new", long.class, long.class, int.class, int.class, int.class, int.class, int.class, int.class, float.class);
	private static final MethodHandle LIBRARY_NEW = bind("mc_library_new", long.class, long.class, long.class, long.class, int.class);
	private static final MethodHandle PIPELINE_NEW = bind("mc_pipeline_new", long.class, long.class, long.class, long.class, long.class, long.class, long.class, long.class, int.class);
	private static final MethodHandle DEPTH_STATE_NEW = bind("mc_depth_state_new", long.class, long.class, int.class, int.class);
	private static final MethodHandle ENC_NEW = bind("mc_enc_new", long.class, long.class);
	private static final MethodHandle ENC_COMMIT = bind("mc_enc_commit", long.class, long.class);
	private static final MethodHandle CMD_WAIT = bind("mc_cmd_wait", void.class, long.class);
	private static final MethodHandle CMD_DONE = bind("mc_cmd_done", int.class, long.class);
	private static final MethodHandle ENC_EMPTY = bind("mc_enc_empty", int.class, long.class);
	private static final MethodHandle CMD_GPU_END = bind("mc_cmd_gpu_end", double.class, long.class);
	private static final MethodHandle CMD_GPU_START = bind("mc_cmd_gpu_start", double.class, long.class);
	private static final MethodHandle HOST_SECONDS = bind("mc_host_seconds", double.class);
	private static final MethodHandle CADENCE_PRESENT = bind("mc_cadence_present", void.class, long.class, int.class);
	private static final MethodHandle CADENCE_HANDLER = bind("mc_cadence_handler", long.class, int.class);
	private static final MethodHandle CADENCE_PRESENTED = bind("mc_cadence_presented", long.class, int.class);
	private static final MethodHandle CMD_GPU_US = bind("mc_cmd_gpu_us", double.class, long.class);
	private static final MethodHandle DIAG_ENABLE = bind("mc_diag_enable", void.class, double.class);
	private static final MethodHandle GPUCOUNT_ENABLE = bind("mc_gpucount_enable", void.class, long.class, int.class, int.class);  // -Dmcopt.metal.gpuCount (mcmetal.m, GPU counting)
	private static final MethodHandle GPUCOUNT_LABEL = bind("mc_gpucount_label", void.class, long.class);
	private static final MethodHandle CPU_FLAGS = bind("mc_cpu_flags", void.class, int.class);
	private static final MethodHandle POOL_ADD = bind("mc_pool_add", int.class, long.class, long.class, int.class);
	private static final MethodHandle POOL_TAKE = bind("mc_pool_take", long.class, long.class, long.class);
	private static final MethodHandle BUFFER_LENGTH = bind("mc_buffer_length", long.class, long.class);
	private static final MethodHandle PROFILE_BEGIN = bind("mc_profile_begin", int.class, long.class, int.class);
	private static final MethodHandle RP_LOG = bind("mc_set_rp_log", void.class, int.class);
	private static final MethodHandle PROFILE_END = bind("mc_profile_end", long.class, long.class, long.class);
	private static final MethodHandle PROFILE_READ = bind("mc_profile_read", void.class, long.class, long.class, int.class, long.class);
	private static final MethodHandle PROFILE_READ_ABS = bind("mc_profile_read_abs", void.class, long.class, long.class, int.class, long.class);
	private static final MethodHandle PROFILE_COUNT = bind("mc_profile_count", int.class, long.class);
	private static final MethodHandle DEVICE_ALLOCATED = bind("mc_device_allocated", long.class, long.class);
	private static final MethodHandle PASS_TEST = bind("mc_pass_test", void.class, long.class, int.class, int.class);
	private static final MethodHandle TEXTURE_RESIDENT = bind("mc_texture_resident", int.class, long.class, long.class, int.class);
	private static final MethodHandle ENC_COUNTERS = bind("mc_enc_counters", void.class, long.class);
	private static final MethodHandle PROFILE_LABELS = bind("mc_profile_labels", void.class, long.class, long.class, int.class, int.class);
	private static final MethodHandle BLIT_BUFFER = bind("mc_blit_buffer", void.class, long.class, long.class, long.class, long.class, long.class, long.class);
	private static final MethodHandle BLIT_FILL = bind("mc_blit_fill", void.class, long.class, long.class, long.class, long.class, int.class);
	private static final MethodHandle BLIT_BUFFER_TO_TEXTURE = bind("mc_blit_buffer_to_texture", void.class,
		long.class, long.class, long.class, int.class, int.class, long.class, int.class, int.class, int.class, int.class, int.class, int.class);
	private static final MethodHandle BLIT_TEXTURE_TO_BUFFER = bind("mc_blit_texture_to_buffer", void.class,
		long.class, long.class, int.class, int.class, int.class, int.class, int.class, long.class, long.class, int.class);
	private static final MethodHandle BLIT_TEXTURE_TO_TEXTURE = bind("mc_blit_texture_to_texture", void.class,
		long.class, long.class, long.class, int.class, int.class, int.class, int.class, int.class, int.class, int.class);
	private static final MethodHandle RENDER_BEGIN = bind("mc_render_begin", int.class,
		long.class, int.class, long.class, long.class, long.class, int.class, float.class, int.class, int.class);
	private static final MethodHandle DISCARD = bind("mc_discard", void.class, long.class, long.class);
	private static final MethodHandle R_PIPELINE = bind("mc_r_pipeline", void.class, long.class, long.class, long.class, int.class, int.class, float.class, float.class, int.class);
	private static final MethodHandle R_BUFFER = bind("mc_r_buffer", void.class, long.class, int.class, long.class, long.class);
	private static final MethodHandle R_VERTEX_BUFFER = bind("mc_r_vertex_buffer", void.class, long.class, int.class, long.class, long.class);
	private static final MethodHandle R_BYTES = bind("mc_r_bytes", void.class, long.class, int.class, long.class, int.class);
	private static final MethodHandle R_TEXTURE = bind("mc_r_texture", void.class, long.class, int.class, long.class, long.class);
	private static final MethodHandle R_SCISSOR = bind("mc_r_scissor", void.class, long.class, int.class, int.class, int.class, int.class);
	private static final MethodHandle R_INDEX = bind("mc_r_index", void.class, long.class, long.class, int.class);
	private static final MethodHandle R_USE = bind("mc_r_use", void.class, long.class, long.class);
	private static final MethodHandle GPU_ADDRESS = bind("mc_buffer_gpu_address", long.class, long.class);
	private static final MethodHandle PRE_BLIT_BUFFER = bind("mc_pre_blit_buffer", void.class, long.class, long.class, long.class, long.class, long.class, long.class);
	private static final MethodHandle PRE_FILL = bind("mc_pre_fill", void.class, long.class, long.class, long.class, long.class, int.class);
	private static final MethodHandle RENDER_RESUME = bind("mc_render_resume", void.class, long.class, long.class);
	private static final MethodHandle R_DRAW = bind("mc_r_draw", void.class, long.class, int.class, int.class, int.class, int.class);
	private static final MethodHandle R_DRAW_INDEXED = bind("mc_r_draw_indexed", void.class, long.class, int.class, int.class, int.class, int.class, int.class);
	private static final MethodHandle R_MULTI_DRAW_INDEXED = bind("mc_r_multi_draw_indexed", void.class, long.class, long.class, int.class, int.class, int.class);
	private static final MethodHandle R_MULTI_DRAW_INDEXED_SEPARATE = bind("mc_r_multi_draw_indexed_separate", void.class, long.class, long.class, long.class, long.class, int.class);
	private static final MethodHandle R_MULTI_DRAW = bind("mc_r_multi_draw", void.class, long.class, long.class, int.class, int.class, int.class);
	private static final MethodHandle R_MULTI_DRAW_SEPARATE = bind("mc_r_multi_draw_separate", void.class, long.class, long.class, long.class, int.class);
	private static final MethodHandle R_DRAW_INDEXED_INDIRECT = bind("mc_r_draw_indexed_indirect", void.class, long.class, long.class, long.class, int.class);
	private static final MethodHandle R_DRAW_INDIRECT = bind("mc_r_draw_indirect", void.class, long.class, long.class, long.class, int.class);
	private static final MethodHandle R_DEBUG_PUSH = bind("mc_r_debug_push", void.class, long.class, long.class);
	private static final MethodHandle R_DEBUG_POP = bind("mc_r_debug_pop", void.class, long.class);
	private static final MethodHandle R_LABEL = bind("mc_r_label", void.class, long.class, long.class);
	private static final MethodHandle CLEAR_RECT = bind("mc_clear_rect", void.class, long.class, long.class, long.class,
		float.class, float.class, float.class, float.class, float.class, int.class, int.class, int.class, int.class, int.class);
	private static final MethodHandle LAYER_CONFIGURE = bind("mc_layer_configure", void.class, long.class, long.class, int.class, int.class, int.class);
	private static final MethodHandle LAYER_NEXT = bind("mc_layer_next", long.class, long.class);
	private static final MethodHandle LAYER_REFRESH_HZ = bind("mc_layer_refresh_hz", int.class, long.class);
	private static final MethodHandle PRESENT = bind("mc_present", void.class, long.class, long.class, long.class);
	private static final MethodHandle PRESENT_QUEUED = bind("mc_present_queued", int.class, long.class, long.class, long.class);
	private static final MethodHandle PRESENT_SKIPPED = bind("mc_present_skipped", long.class);
	private static final MethodHandle PRESENT_QUEUED_ACQUIRE = bind("mc_present_queued_acquire", int.class, long.class, long.class, long.class, long.class);
	private static final MethodHandle PRESENT_DROPPED = bind("mc_present_dropped", long.class);
	private static final MethodHandle PRESENT_FRESH_ACQUIRE = bind("mc_present_fresh_acquire", void.class, int.class);
	private static final MethodHandle PACE_ADAPT = bind("mc_pace_adapt", void.class, int.class);
	private static final MethodHandle PACE_FOLLOW = bind("mc_pace_follow", void.class, int.class);
	private static final MethodHandle PACE_MIN_RATIO = bind("mc_pace_min_ratio", void.class, double.class);
	private static final MethodHandle PACE_DISPLAY = bind("mc_pace_display", int.class);
	private static final MethodHandle MATH_MODE = bind("mc_math_mode", void.class, int.class);
	private static final MethodHandle PACE_EXTRA_MS = bind("mc_pace_extra_ms", double.class);
	private static final MethodHandle PACE = bind("mc_pace", int.class, double.class);
	private static final MethodHandle SLEEP_PRECISE = bind("mc_sleep_precise", void.class, long.class);

	private Native() {
	}

	// The wrappers below exist only to turn invokeExact's Throwable into unchecked exceptions.

	static long create(long name, int nameCap, long err, int errCap) { try { long c = (long) CREATE.invokeExact(name, nameCap, err, errCap); if (FrameCapture.ON) FrameCapture.Own.ctx = c; return c; } catch (Throwable t) { throw rethrow(t); } }
	static long maxBufferLength(long ctx) { try { return (long) MAX_BUFFER_LENGTH.invokeExact(ctx); } catch (Throwable t) { throw rethrow(t); } }
	static void release(long obj) { try { RELEASE.invokeExact(obj); } catch (Throwable t) { throw rethrow(t); } }
	static long bufferNew(long ctx, long size) { try { return (long) BUFFER_NEW.invokeExact(ctx, size); } catch (Throwable t) { throw rethrow(t); } }
	static long bufferPrivate(long ctx, long src, long size) { try { return (long) BUFFER_PRIVATE.invokeExact(ctx, src, size); } catch (Throwable t) { throw rethrow(t); } }
	static long bufferContents(long buffer) { try { return (long) BUFFER_CONTENTS.invokeExact(buffer); } catch (Throwable t) { throw rethrow(t); } }
	static long textureNew(long ctx, int format, int w, int h, int layers, int mips, int usage, int cube) { try { return (long) TEXTURE_NEW.invokeExact(ctx, format, w, h, layers, mips, usage, cube); } catch (Throwable t) { throw rethrow(t); } }
	static long textureView(long texture, int baseMip, int mips) { try { return (long) TEXTURE_VIEW.invokeExact(texture, baseMip, mips); } catch (Throwable t) { throw rethrow(t); } }
	static long textureBuffer(long ctx, long buffer, int format, long offset, long length, int texelSize) { try { return (long) TEXTURE_BUFFER.invokeExact(ctx, buffer, format, offset, length, texelSize); } catch (Throwable t) { throw rethrow(t); } }
	static long textureBufferAlignment(long ctx, int format) { try { return (long) TEXTURE_BUFFER_ALIGNMENT.invokeExact(ctx, format); } catch (Throwable t) { throw rethrow(t); } }
	static long samplerNew(long ctx, int u, int v, int min, int mag, int mip, int aniso, float maxLod) { try { long h = (long) SAMPLER_NEW.invokeExact(ctx, u, v, min, mag, mip, aniso, maxLod); if (FrameCapture.ON) FrameCapture.sampler(h, u, v, min, mag, mip, aniso, maxLod); return h; } catch (Throwable t) { throw rethrow(t); } }
	public static long libraryNew(long ctx, long source, long err, int errCap) { try { long h = (long) LIBRARY_NEW.invokeExact(ctx, source, err, errCap); if (FrameCapture.ON) FrameCapture.library(h, source); return h; } catch (Throwable t) { throw rethrow(t); } }
	public static long pipelineNew(long ctx, long vlib, long vname, long flib, long fname, long desc, long err, int errCap) { try { long h = (long) PIPELINE_NEW.invokeExact(ctx, vlib, vname, flib, fname, desc, err, errCap); if (FrameCapture.ON) FrameCapture.pipeline(h, vlib, vname, flib, fname, desc); return h; } catch (Throwable t) { throw rethrow(t); } }
	public static long depthStateNew(long ctx, int compare, int write) { try { long h = (long) DEPTH_STATE_NEW.invokeExact(ctx, compare, write); if (FrameCapture.ON) FrameCapture.depthState(h, compare, write); return h; } catch (Throwable t) { throw rethrow(t); } }
	static long encNew(long ctx) { try { return (long) ENC_NEW.invokeExact(ctx); } catch (Throwable t) { throw rethrow(t); } }
	static long encCommit(long enc) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.beforeCommit(); try { long c = (long) ENC_COMMIT.invokeExact(enc); if (FrameCapture.FULL) FrameCapture.afterCommit(FrameCapture.Own.ctx); return c; } catch (Throwable t) { throw rethrow(t); } }
	static void cmdWait(long cmd) { try { CMD_WAIT.invokeExact(cmd); } catch (Throwable t) { throw rethrow(t); } }
	static boolean cmdDone(long cmd) { try { return (int) CMD_DONE.invokeExact(cmd) != 0; } catch (Throwable t) { throw rethrow(t); } }
	static boolean encEmpty(long enc) { try { return (int) ENC_EMPTY.invokeExact(enc) != 0; } catch (Throwable t) { throw rethrow(t); } }
	static double cmdGpuEnd(long cmd) { try { return (double) CMD_GPU_END.invokeExact(cmd); } catch (Throwable t) { throw rethrow(t); } }
	static double cmdGpuStart(long cmd) { try { return (double) CMD_GPU_START.invokeExact(cmd); } catch (Throwable t) { throw rethrow(t); } }
	static double hostSeconds() { try { return (double) HOST_SECONDS.invokeExact(); } catch (Throwable t) { throw rethrow(t); } }
	static void cadencePresent(long drawable, int slot) { try { CADENCE_PRESENT.invokeExact(drawable, slot); } catch (Throwable t) { throw rethrow(t); } }
	static long cadenceHandler(int slot) { try { return (long) CADENCE_HANDLER.invokeExact(slot); } catch (Throwable t) { throw rethrow(t); } }
	static long cadencePresented(int slot) { try { return (long) CADENCE_PRESENTED.invokeExact(slot); } catch (Throwable t) { throw rethrow(t); } }
	static double cmdGpuMicros(long cmd) { try { return (double) CMD_GPU_US.invokeExact(cmd); } catch (Throwable t) { throw rethrow(t); } }
	static void diagEnable(double thresholdMs) { try { DIAG_ENABLE.invokeExact(thresholdMs); } catch (Throwable t) { throw rethrow(t); } }
	static void gpuCountEnable(String path, int every, boolean groups) {
		try (var stack = org.lwjgl.system.MemoryStack.stackPush()) { GPUCOUNT_ENABLE.invokeExact(org.lwjgl.system.MemoryUtil.memAddress(stack.UTF8(path)), every, groups ? 1 : 0); } catch (Throwable t) { throw rethrow(t); }
	}
	static void gpuCountLabel(String name) {
		try (var stack = org.lwjgl.system.MemoryStack.stackPush()) { GPUCOUNT_LABEL.invokeExact(org.lwjgl.system.MemoryUtil.memAddress(stack.UTF8(name))); } catch (Throwable t) { throw rethrow(t); }
	}
	static void cpuFlags(int flags) { try { CPU_FLAGS.invokeExact(flags); } catch (Throwable t) { throw rethrow(t); } }
	static boolean poolAdd(long ctx, long size, int delayMs) { try { return (int) POOL_ADD.invokeExact(ctx, size, delayMs) != 0; } catch (Throwable t) { throw rethrow(t); } }
	static long poolTake(long minLength, long maxLength) { try { return (long) POOL_TAKE.invokeExact(minLength, maxLength); } catch (Throwable t) { throw rethrow(t); } }
	static long bufferLength(long buffer) { try { return (long) BUFFER_LENGTH.invokeExact(buffer); } catch (Throwable t) { throw rethrow(t); } }
	/** Measurement: log every render encoder's load / store actions (the traced submit only). */
	static void rpLog(boolean on) { try { RP_LOG.invokeExact(on ? 1 : 0); } catch (Throwable t) { throw rethrow(t); } }
	static boolean profileBegin(long enc, int maxEncoders) { try { return (int) PROFILE_BEGIN.invokeExact(enc, maxEncoders) != 0; } catch (Throwable t) { throw rethrow(t); } }
	static long profileEnd(long enc, long countOut) { try { return (long) PROFILE_END.invokeExact(enc, countOut); } catch (Throwable t) { throw rethrow(t); } }
	static void profileRead(long ctx, long samples, int count, long out) { try { PROFILE_READ.invokeExact(ctx, samples, count, out); } catch (Throwable t) { throw rethrow(t); } }
	static void profileReadAbs(long ctx, long samples, int count, long out) { try { PROFILE_READ_ABS.invokeExact(ctx, samples, count, out); } catch (Throwable t) { throw rethrow(t); } }
	static void profileLabels(long enc, long out, int stride, int max) { try { PROFILE_LABELS.invokeExact(enc, out, stride, max); } catch (Throwable t) { throw rethrow(t); } }
	static void encCounters(long out) { try { ENC_COUNTERS.invokeExact(out); } catch (Throwable t) { throw rethrow(t); } }
	static boolean textureResident(long ctx, long texture, int add) { try { return (int) TEXTURE_RESIDENT.invokeExact(ctx, texture, add) != 0; } catch (Throwable t) { throw rethrow(t); } }
	static void passTest(long enc, int n, int mode) { try { PASS_TEST.invokeExact(enc, n, mode); } catch (Throwable t) { throw rethrow(t); } }
	static long deviceAllocated(long ctx) { try { return (long) DEVICE_ALLOCATED.invokeExact(ctx); } catch (Throwable t) { throw rethrow(t); } }
	static int profileCount(long enc) { try { return (int) PROFILE_COUNT.invokeExact(enc); } catch (Throwable t) { throw rethrow(t); } }
	static void blitBuffer(long enc, long src, long srcOff, long dst, long dstOff, long size) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.blitBuffer(false, src, srcOff, dst, dstOff, size); try { BLIT_BUFFER.invokeExact(enc, src, srcOff, dst, dstOff, size); } catch (Throwable t) { throw rethrow(t); } }
	static void fillBuffer(long enc, long buffer, long offset, long length, int value) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.fill(false, buffer, offset, length, value); try { BLIT_FILL.invokeExact(enc, buffer, offset, length, value); } catch (Throwable t) { throw rethrow(t); } }
	static void blitBufferToTexture(long enc, long src, long off, int bytesPerRow, int bytesPerImage, long dst, int slice, int mip, int x, int y, int w, int h) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.blitBufferToTexture(src, off, bytesPerRow, bytesPerImage, dst, slice, mip, x, y, w, h); try { BLIT_BUFFER_TO_TEXTURE.invokeExact(enc, src, off, bytesPerRow, bytesPerImage, dst, slice, mip, x, y, w, h); } catch (Throwable t) { throw rethrow(t); } }
	static void blitTextureToBuffer(long enc, long src, int mip, int x, int y, int w, int h, long dst, long off, int bytesPerRow) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.blitTextureToBuffer(src, mip, x, y, w, h, dst, off, bytesPerRow); try { BLIT_TEXTURE_TO_BUFFER.invokeExact(enc, src, mip, x, y, w, h, dst, off, bytesPerRow); } catch (Throwable t) { throw rethrow(t); } }
	static void blitTextureToTexture(long enc, long src, long dst, int mip, int dx, int dy, int sx, int sy, int w, int h) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.blitTextureToTexture(src, dst, mip, dx, dy, sx, sy, w, h); try { BLIT_TEXTURE_TO_TEXTURE.invokeExact(enc, src, dst, mip, dx, dy, sx, sy, w, h); } catch (Throwable t) { throw rethrow(t); } }
	/** 0: opened a new render encoder; 1: continued the open one (same attachments); 2: continued it after clearing depth in place. */
	public static int renderBegin(long enc, int count, long colors, long clears, long depth, int clearDepth, float depthValue, int w, int h) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.renderBegin(enc, count, colors, clears, depth, clearDepth, depthValue, w, h); try { return (int) RENDER_BEGIN.invokeExact(enc, count, colors, clears, depth, clearDepth, depthValue, w, h); } catch (Throwable t) { throw rethrow(t); } }
	static void discard(long enc, long texture) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.discard(texture); try { DISCARD.invokeExact(enc, texture); } catch (Throwable t) { throw rethrow(t); } }
	public static void pipeline(long enc, long pso, long depth, int cull, int wireframe, float biasConstant, float biasSlope, int primitive) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.pipeline(pso, depth, cull, wireframe, biasConstant, biasSlope, primitive); try { R_PIPELINE.invokeExact(enc, pso, depth, cull, wireframe, biasConstant, biasSlope, primitive); } catch (Throwable t) { throw rethrow(t); } }
	public static void buffer(long enc, int index, long buffer, long offset) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.buffer(false, index, buffer, offset); try { R_BUFFER.invokeExact(enc, index, buffer, offset); } catch (Throwable t) { throw rethrow(t); } }
	public static void vertexBuffer(long enc, int index, long buffer, long offset) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.buffer(true, index, buffer, offset); try { R_VERTEX_BUFFER.invokeExact(enc, index, buffer, offset); } catch (Throwable t) { throw rethrow(t); } }
	public static void bytes(long enc, int index, long bytes, int length) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.bytes(index, bytes, length); try { R_BYTES.invokeExact(enc, index, bytes, length); } catch (Throwable t) { throw rethrow(t); } }
	public static void texture(long enc, int index, long texture, long sampler) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.texture(index, texture, sampler); try { R_TEXTURE.invokeExact(enc, index, texture, sampler); } catch (Throwable t) { throw rethrow(t); } }
	public static void scissor(long enc, int x, int y, int w, int h) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.scissor(x, y, w, h); try { R_SCISSOR.invokeExact(enc, x, y, w, h); } catch (Throwable t) { throw rethrow(t); } }
	public static void index(long enc, long buffer, int intIndices) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.index(buffer, intIndices); try { R_INDEX.invokeExact(enc, buffer, intIndices); } catch (Throwable t) { throw rethrow(t); } }
	static void useResource(long enc, long buffer) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.use(buffer); try { R_USE.invokeExact(enc, buffer); } catch (Throwable t) { throw rethrow(t); } }
	static long gpuAddress(long buffer) { try { return (long) GPU_ADDRESS.invokeExact(buffer); } catch (Throwable t) { throw rethrow(t); } }
	static void preBlitBuffer(long enc, long src, long srcOffset, long dst, long dstOffset, long size) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.blitBuffer(true, src, srcOffset, dst, dstOffset, size); try { PRE_BLIT_BUFFER.invokeExact(enc, src, srcOffset, dst, dstOffset, size); } catch (Throwable t) { throw rethrow(t); } }
	static void preFill(long enc, long buffer, long offset, long length, int value) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.fill(true, buffer, offset, length, value); try { PRE_FILL.invokeExact(enc, buffer, offset, length, value); } catch (Throwable t) { throw rethrow(t); } }
	static void renderResume(long enc, long compute) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.unsupported("renderResume"); try { RENDER_RESUME.invokeExact(enc, compute); } catch (Throwable t) { throw rethrow(t); } }
	public static void draw(long enc, int count, int instances, int first, int firstInstance) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.draw("draw", count, instances, first, firstInstance, 0); try { R_DRAW.invokeExact(enc, count, instances, first, firstInstance); } catch (Throwable t) { throw rethrow(t); } }
	public static void drawIndexed(long enc, int count, int instances, int firstIndex, int baseVertex, int firstInstance) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.draw("drawi", count, instances, firstIndex, baseVertex, firstInstance); try { R_DRAW_INDEXED.invokeExact(enc, count, instances, firstIndex, baseVertex, firstInstance); } catch (Throwable t) { throw rethrow(t); } }
	static void multiDrawIndexed(long enc, long params, int drawCount, int instances, int firstInstance) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.multiDraw(true, params, drawCount, instances, firstInstance); try { R_MULTI_DRAW_INDEXED.invokeExact(enc, params, drawCount, instances, firstInstance); } catch (Throwable t) { throw rethrow(t); } }
	static void multiDrawIndexedSeparate(long enc, long offsets, long counts, long baseVertices, int drawCount) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.multiDrawIndexedSeparate(offsets, counts, baseVertices, drawCount); try { R_MULTI_DRAW_INDEXED_SEPARATE.invokeExact(enc, offsets, counts, baseVertices, drawCount); } catch (Throwable t) { throw rethrow(t); } }
	static void multiDraw(long enc, long params, int drawCount, int instances, int firstInstance) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.multiDraw(false, params, drawCount, instances, firstInstance); try { R_MULTI_DRAW.invokeExact(enc, params, drawCount, instances, firstInstance); } catch (Throwable t) { throw rethrow(t); } }
	static void multiDrawSeparate(long enc, long firsts, long counts, int drawCount) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.multiDrawSeparate(firsts, counts, drawCount); try { R_MULTI_DRAW_SEPARATE.invokeExact(enc, firsts, counts, drawCount); } catch (Throwable t) { throw rethrow(t); } }
	static void drawIndexedIndirect(long enc, long buffer, long offset, int drawCount) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.drawIndirect(true, buffer, offset, drawCount); try { R_DRAW_INDEXED_INDIRECT.invokeExact(enc, buffer, offset, drawCount); } catch (Throwable t) { throw rethrow(t); } }
	static void drawIndirect(long enc, long buffer, long offset, int drawCount) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.drawIndirect(false, buffer, offset, drawCount); try { R_DRAW_INDIRECT.invokeExact(enc, buffer, offset, drawCount); } catch (Throwable t) { throw rethrow(t); } }
	static void debugPush(long enc, long label) { try { R_DEBUG_PUSH.invokeExact(enc, label); } catch (Throwable t) { throw rethrow(t); } }
	static void debugPop(long enc) { try { R_DEBUG_POP.invokeExact(enc); } catch (Throwable t) { throw rethrow(t); } }
	static void renderLabel(long enc, long label) { try { R_LABEL.invokeExact(enc, label); } catch (Throwable t) { throw rethrow(t); } }
	static void clearRect(long enc, long color, long depth, float r, float g, float b, float a, float depthValue, int x, int y, int w, int h, int mip) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.clearRect(color, depth, r, g, b, a, depthValue, x, y, w, h, mip); try { CLEAR_RECT.invokeExact(enc, color, depth, r, g, b, a, depthValue, x, y, w, h, mip); } catch (Throwable t) { throw rethrow(t); } }
	static void layerConfigure(long ctx, long layer, int w, int h, int vsync) { try { LAYER_CONFIGURE.invokeExact(ctx, layer, w, h, vsync); } catch (Throwable t) { throw rethrow(t); } }
	static long layerNext(long layer) { try { return (long) LAYER_NEXT.invokeExact(layer); } catch (Throwable t) { throw rethrow(t); } }
	static int layerRefreshHz(long layer) { try { return (int) LAYER_REFRESH_HZ.invokeExact(layer); } catch (Throwable t) { throw rethrow(t); } }
	static void present(long enc, long drawable, long texture) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.present(texture); try { PRESENT.invokeExact(enc, drawable, texture); } catch (Throwable t) { throw rethrow(t); } }
	static int presentQueued(long enc, long drawable, long texture) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.present(texture); try { return (int) PRESENT_QUEUED.invokeExact(enc, drawable, texture); } catch (Throwable t) { throw rethrow(t); } }
	static long presentSkipped() { try { return (long) PRESENT_SKIPPED.invokeExact(); } catch (Throwable t) { throw rethrow(t); } }
	static int presentQueuedAcquire(long enc, long layer, long texture, long cadence) { if (FrameCapture.FULL && FrameCapture.active()) FrameCapture.present(texture); try { return (int) PRESENT_QUEUED_ACQUIRE.invokeExact(enc, layer, texture, cadence); } catch (Throwable t) { throw rethrow(t); } }
	static void paceAdapt(int on) { try { PACE_ADAPT.invokeExact(on); } catch (Throwable t) { throw rethrow(t); } }
	static void paceFollow(int on) { try { PACE_FOLLOW.invokeExact(on); } catch (Throwable t) { throw rethrow(t); } }
	static void paceMinRatio(double ratio) { try { PACE_MIN_RATIO.invokeExact(ratio); } catch (Throwable t) { throw rethrow(t); } }
	static void presentFreshAcquire(int on) { try { PRESENT_FRESH_ACQUIRE.invokeExact(on); } catch (Throwable t) { throw rethrow(t); } }
	static int paceDisplay() { try { return (int) PACE_DISPLAY.invokeExact(); } catch (Throwable t) { throw rethrow(t); } }
	static void mathMode(int mode) { try { MATH_MODE.invokeExact(mode); } catch (Throwable t) { throw rethrow(t); } }
	static double paceExtraMs() { try { return (double) PACE_EXTRA_MS.invokeExact(); } catch (Throwable t) { throw rethrow(t); } }
	static long presentDropped() { try { return (long) PRESENT_DROPPED.invokeExact(); } catch (Throwable t) { throw rethrow(t); } }
	static void sleepPrecise(long ns) { try { SLEEP_PRECISE.invokeExact(ns); } catch (Throwable t) { throw rethrow(t); } }
	static boolean pace(double marginSeconds) { try { return (int) PACE.invokeExact(marginSeconds) != 0; } catch (Throwable t) { throw rethrow(t); } }

	private static RuntimeException rethrow(Throwable t) {
		if (t instanceof RuntimeException r) return r;
		if (t instanceof Error e) throw e;
		return new IllegalStateException(t);
	}
}
