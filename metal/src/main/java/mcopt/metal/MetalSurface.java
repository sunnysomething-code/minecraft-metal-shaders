package mcopt.metal;

import mcopt.metal.bindings.MetalCalls;
import mcopt.metal.blaze.GlfwMetalView;
import mcopt.metal.blaze.MetalSubmission;

/**
 * A CAMetalLayer on the GLFW window. The drawable is fetched at blit time rather than frame start: holding it for
 * the whole frame only adds latency and can stall on a drawable the display hasn't released yet.
 */
final class MetalSurface implements AutoCloseable {
	/** With vsync off, present only the last frame that makes each refresh (see mc_pace); -Dmcopt.metal.pace=false presents every frame. */
	private static final boolean PACE = Boolean.parseBoolean(System.getProperty("mcopt.metal.pace", "true"));
	/** How long before a refresh a finished frame has to reach the compositor to be shown on it. */
	/** -Dmcopt.metal.paceMarginMs: how long before a refresh the paced present must be done (the compositor's latch); default 2. */
	private static final double PACE_MARGIN_S = Double.parseDouble(System.getProperty("mcopt.metal.paceMarginMs", "2")) / 1000;
	/** -Dmcopt.metal.drawables=2|3: the layer's maximumDrawableCount (default 3). */
	private static final int DRAWABLES = Integer.getInteger("mcopt.metal.drawables", 0);
	/**
	 * -Dmcopt.metal.paceSync=true: the paced presents (vsync off) go out with display sync on, so each latches at a vblank. On
	 * the laptop's 120 Hz 5K display at ~1800 fps, paced presents without display sync reach the screen in pairs ~1.9 ms apart
	 * every 16.7 ms (a 60 Hz cadence); with vsync the grid is a clean 8.33 ms.
	 */
	private static final boolean PACE_SYNC = Boolean.getBoolean("mcopt.metal.paceSync");
	/**
	 * -Dmcopt.metal.paceAdapt=true: the pacer's margin learns the compositor's latch from scanout times (mc_pace in mcmetal.m): a
	 * paced frame shown more than half a refresh after the refresh it was aimed at adds lead, a frame on time takes a little away.
	 */
	static final boolean PACE_ADAPT = Boolean.getBoolean("mcopt.metal.paceAdapt");
	/**
	 * (1.1.1) -Dmcopt.metal.paceFollow=true: the pacer's refresh grid comes from the display the window is on, not the main display
	 * (mc_pace_follow in mcmetal.m). Native shading turns it on unless set (Shade.init).
	 */
	private static final boolean PACE_FOLLOW = Boolean.getBoolean("mcopt.metal.paceFollow");
	/**
	 * (2.0.1e) -Dmcopt.metal.vsyncDirect=true (set by Shade.init unless specified): with VSync (FIFO) on, acquire the drawable
	 * and present directly on the frame's command buffer instead of routing through presentQueue=acquire, so FIFO back-pressure
	 * paces the render thread cleanly without silently dropping/skipping presents. VSync-off is unchanged.
	 */
	private static final boolean VSYNC_DIRECT = Boolean.getBoolean("mcopt.metal.vsyncDirect");
	/**
	 * (2.0.1g) -Dmcopt.metal.paceMinRatio=0..1 (set to 0.55 by Shade.init unless specified): with VSync off, never let
	 * mc_pace drop presents when frameInterval >= period * ratio (i.e. near or below display refresh, such as maxFps=120
	 * on 120 Hz or shaded ~100-150 fps); instead let the presentQueue mailbox deliver every refresh cleanly.
	 */
	private static final double PACE_MIN_RATIO = parseNonNegDouble("mcopt.metal.paceMinRatio");
	/**
	 * (2.0.1g) -Dmcopt.metal.presentFreshAcquire=true (set by Shade.init unless specified): in presentQueue=acquire, acquire
	 * the CAMetalDrawable before popping the latest pqHandoff slot and scan all 4 staging slots in pqFill so VSync-off
	 * presents never stall stale frames or falsely skip.
	 */
	private static final boolean PRESENT_FRESH_ACQUIRE = Boolean.getBoolean("mcopt.metal.presentFreshAcquire");

	private static double parseNonNegDouble(String key) {
		String raw = System.getProperty(key);
		if (raw == null || raw.isBlank()) return 0.0;
		try {
			double v = Double.parseDouble(raw.trim());
			return v > 0.0 ? Math.min(v, 1.0) : 0.0;
		} catch (NumberFormatException e) {
			return 0.0;
		}
	}
	private static final String PRESENT_MODE = System.getProperty("mcopt.metal.presentQueue", "");
	private static final boolean QUEUED = "true".equals(PRESENT_MODE) || "acquire".equals(PRESENT_MODE);
	private static final boolean GPU_TIMES = Boolean.getBoolean("mcopt.metal.gpuTimes");
	private static final int MAX_IN_FLIGHT = Integer.getInteger("mcopt.metal.inFlight", 2);
	private static final int VSYNC_IN_FLIGHT = Integer.getInteger("mcopt.metal.vsyncInFlight", -1);

	private final long ctx, layer;
	private final MetalSubmission frames;
	private final GlfwMetalView view;
	private boolean vsync, paced;
	private int width, height, refreshFrames, paceFrames, loggedDisplay;

	MetalSurface(long ctx, long glfwWindow) {
		this.ctx = ctx;
		this.view = new GlfwMetalView(glfwWindow);
		try {
			layer = view.layer();
			frames = new MetalSubmission(ctx, MAX_IN_FLIGHT);
		} catch (RuntimeException | Error failure) {
			view.close();
			throw failure;
		}
	}

	MetalSubmission submission() { return frames; }
	long layer() { return layer; }
	long encoder() { return frames.encoder(); }
	void drain() { frames.drain(); }

	void configure(int width, int height, boolean vsync) {
		if (width <= 0 || height <= 0) return; // GLFW reports zero when minimized.
		if (this.width == width && this.height == height && this.vsync == vsync) return;
		this.width = width;
		this.height = height;
		this.vsync = vsync;
		paced = !vsync && PACE;
		if (PACE_ADAPT) MetalCalls.mc_pace_adapt(paced ? 1 : 0);
		if (PACE_FOLLOW) MetalCalls.mc_pace_follow(1);
		if (PACE_MIN_RATIO > 0) MetalCalls.mc_pace_min_ratio(paced ? PACE_MIN_RATIO : 0);
		if (PRESENT_FRESH_ACQUIRE) MetalCalls.mc_present_fresh_acquire(1);
		MetalCalls.mc_layer_configure(ctx, layer, width, height, (vsync || PACE_SYNC && paced ? 1 : 0) | DRAWABLES << 8);
		boolean direct = vsync && VSYNC_DIRECT;
		FrameWait.setVsync(direct, direct ? MetalCalls.mc_layer_refresh_hz(layer) : 0);
	}

	/** The Texture is borrowed through this call. Acquisition stays at the end of the frame. */
	void swap(long texture) {
		boolean direct = vsync && VSYNC_DIRECT;
		FrameWait.markPresentedVsync(false);
		if (direct && (refreshFrames++ & 255) == 0) {
			int hz = MetalCalls.mc_layer_refresh_hz(layer);
			if (hz > 0) FrameWait.setVsync(true, hz);
		}
		if (paced && PACE_FOLLOW && (paceFrames++ & 255) == 0) {
			int display = Native.paceDisplay();
			if (display != 0 && display != loggedDisplay) {
				System.out.println("[mcopt] metal: frames paced to the refreshes of display " + Integer.toUnsignedString(display));
				loggedDisplay = display;
			}
		}
		// Use the same zero-based index as GpuTimes.submit, including extra submits between frames.
		long index = frames.recordingIndex() - 1;
		long drawable = 0;
		if (texture != 0 && (!paced || MetalCalls.mc_pace(PACE_MARGIN_S) != 0)) {
			if (!direct && "acquire".equals(PRESENT_MODE)) {
				int queued = Native.presentQueuedAcquire(encoder(), layer, texture, GPU_TIMES && index < Integer.MAX_VALUE ? index : -1);
				if (GPU_TIMES && queued != 0) GpuTimes.presentQueued(index);
			} else {
				long start = WaitStats.ON ? System.nanoTime() : 0;
				drawable = MetalCalls.mc_layer_next(layer);
				if (WaitStats.ON) WaitStats.wait(WaitStats.DRAWABLE, System.nanoTime() - start, 0);
				if (drawable != 0) {
					if (!direct && QUEUED) {
						int queued = Native.presentQueued(encoder(), drawable, texture);
						if (GPU_TIMES && queued != 0) GpuTimes.present(index, drawable);
					} else {
						if (GPU_TIMES) GpuTimes.present(index, drawable);
						Native.present(encoder(), drawable, texture);
					}
					if (direct) FrameWait.markPresentedVsync(true);
				}
			}
		}
		int limit = direct && VSYNC_IN_FLIGHT >= 0 ? Math.min(MAX_IN_FLIGHT, VSYNC_IN_FLIGHT) : MAX_IN_FLIGHT;
		frames.submit(drawable, limit);
		if (direct) FrameWait.paceVsync();
		// FrameLog and encoder samples use zero-based submission indices. A frame
		// can issue extra submits for readback or uploads before its final swap.
		if (WaitStats.ON) WaitStats.frame(index);
	}

	@Override
	public void close() {
		try {
			frames.close();
		} finally {
			FrameWait.setVsync(false, 0);
			view.close();
		}
	}
}
