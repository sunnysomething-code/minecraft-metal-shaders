// SPDX-License-Identifier: Apache-2.0
package mcopt.metal;

import mcopt.metal.bindings.MetalCalls;
import mcopt.metal.blaze.MetalAttachments;
import mcopt.metal.blaze.MetalTargets;
import mcopt.metal.blaze.BlazePrograms;
import mcopt.metal.blaze.BlazeVertices;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** The 1.20.1 client owns one GLFW window. mcopt's Ctx, shader/pipeline caches and queue live for the process. */
public final class MetalBackend {
	private static long context, window;
	private static String deviceName;
	public static String deviceName() { return deviceName; }
	private static MetalSurface surface;
	private static MetalTargets targets;
	private static BlazePrograms programs;
	private static BlazeVertices vertices;
	private static long presentTexture;

	private MetalBackend() {}

	public static boolean enabled() {
		return Boolean.parseBoolean(System.getProperty("mcopt.metal", "true"));
	}

	public static long context() {
		if (context == 0) {
			try (var stack = MemoryStack.stackPush()) {
				var name = stack.calloc(256);
				var error = stack.calloc(1024);
				context = Native.create(MemoryUtil.memAddress(name), name.remaining(), MemoryUtil.memAddress(error), error.remaining());
				if (context == 0) throw new IllegalStateException("Cannot open Metal device: " + MemoryUtil.memUTF8(MemoryUtil.memAddress(error)));
				deviceName = MemoryUtil.memUTF8(MemoryUtil.memAddress(name));
				System.out.println("[mcopt] Metal device: " + deviceName);
			}
		}
		return context;
	}

	public static void open(long glfwWindow) {
		if (surface != null) throw new IllegalStateException("A Metal window is already open");
		surface = new MetalSurface(context(), glfwWindow);
		try {
			targets = new MetalTargets(surface.submission());
			programs = new BlazePrograms(surface.submission());
			vertices = new BlazeVertices(surface.submission());
		} catch (RuntimeException | Error failure) {
			surface.close();
			surface = null;
			throw failure;
		}
		window = glfwWindow;
	}

	public static boolean owns(long glfwWindow) { return surface != null && glfwWindow == window; }
	public static MetalTargets targets() { return targets; }
	public static BlazePrograms programs() { return programs; }
	public static BlazeVertices vertices() { return vertices; }
	public static boolean active() { return surface != null; }

	/** Fail on the Java side while the original caller and method signature are still available. */
	public static void requireGlContext(String operation) {
		if (active()) throw new UnsupportedOperationException("OpenGL dispatch on a Metal window: " + operation);
	}
	public static void drain() { surface.drain(); }
	public static mcopt.metal.blaze.MetalSubmission submission() { return surface.submission(); }
	public static long encoder() { return surface.encoder(); }
	public static long layer() { return surface.layer(); }

	public static void configure(int width, int height, boolean vsync) {
		surface.configure(width, height, vsync);
		targets.configureDefault(width, height);
	}

	public static void present(MetalAttachments target) {
		if (mcopt.metal.rec.Rec.ON) mcopt.metal.rec.Rec.frame(context, encoder(), target.color(), target.width(), target.height());
		long next = MetalCalls.mc_blaze_retain(target.color());
		MetalCalls.mc_release(presentTexture);
		presentTexture = next;
	}

	public static void swap() {
		long texture = presentTexture;
		presentTexture = 0;
		try {
			targets.endUploads();
			surface.swap(texture);
		} finally {
			MetalCalls.mc_release(texture);
		}
	}

	public static void close() {
		try {
			MetalCalls.mc_release(presentTexture);
			presentTexture = 0;
			programs.close();
			vertices.close();
			targets.close();
		} finally {
			try {
				surface.close();
			} finally {
				surface = null;
				targets = null;
				programs = null;
				vertices = null;
				window = 0;
			}
		}
	}
}
