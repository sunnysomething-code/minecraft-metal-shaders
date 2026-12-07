// SPDX-License-Identifier: Apache-2.0
package mcopt.metal;

import mcopt.metal.bindings.MetalCalls;
import mcopt.metal.blaze.MetalAttachments;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** The 1.20.1 client owns one GLFW window. mcopt's Ctx, shader/pipeline caches and queue live for the process. */
public final class MetalBackend {
	private static long context, window;
	private static MetalSurface surface;
	private static MetalAttachments finalTarget;

	private MetalBackend() {}

	public static boolean enabled() {
		return Boolean.parseBoolean(System.getProperty("mcopt.metal", "true"));
	}

	public static long context() {
		if (context == 0) {
			try (var stack = MemoryStack.stackPush()) {
				var name = stack.calloc(256);
				var error = stack.calloc(1024);
				context = MetalCalls.mc_create(MemoryUtil.memAddress(name), name.remaining(), MemoryUtil.memAddress(error), error.remaining());
				if (context == 0) throw new IllegalStateException("Cannot open Metal device: " + MemoryUtil.memUTF8(error));
				System.out.println("[mcopt] Metal device: " + MemoryUtil.memUTF8(name));
			}
		}
		return context;
	}

	public static void open(long glfwWindow) {
		if (surface != null) throw new IllegalStateException("A Metal window is already open");
		surface = new MetalSurface(context(), glfwWindow);
		window = glfwWindow;
	}

	public static boolean owns(long glfwWindow) { return surface != null && glfwWindow == window; }
	public static boolean active() { return surface != null; }
	public static long encoder() { return surface.encoder(); }
	public static long layer() { return surface.layer(); }

	public static void configure(int width, int height, boolean vsync) {
		surface.configure(width, height, vsync);
	}

	public static void present(MetalAttachments target) { finalTarget = target; }

	public static void swap() {
		var target = finalTarget;
		finalTarget = null;
		surface.swap(target == null ? 0 : target.color());
	}

	public static void close() {
		try {
			surface.close();
		} finally {
			finalTarget = null;
			surface = null;
			window = 0;
		}
	}
}
