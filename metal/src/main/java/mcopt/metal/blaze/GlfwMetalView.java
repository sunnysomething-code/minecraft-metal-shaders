// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import mcopt.metal.bindings.MetalCalls;
import org.lwjgl.glfw.GLFWNativeCocoa;

/** Owned by MetalSurface and confined to GLFW's main thread. The layer is borrowed from this view. */
public final class GlfwMetalView implements AutoCloseable {
	private final Thread owner;
	private long view;

	public GlfwMetalView(long window) {
		if (window == 0) throw new IllegalArgumentException("Null GLFW window");
		owner = Thread.currentThread();
		view = MetalCalls.mc_glfw_view_new(GLFWNativeCocoa.glfwGetCocoaWindow(window));
		if (view == 0) throw new IllegalStateException("Cannot attach the Metal view to the GLFW window on the Cocoa main thread");
	}

	public long layer() {
		checkThread();
		if (view == 0) throw new IllegalStateException("Metal view closed");
		return MetalCalls.mc_glfw_view_layer(view);
	}

	private void checkThread() {
		if (owner != Thread.currentThread()) throw new IllegalStateException("Metal view accessed outside its GLFW thread");
	}

	@Override
	public void close() {
		checkThread();
		if (view != 0) {
			MetalCalls.mc_layer_detach(layer());
			MetalCalls.mc_glfw_view_free(view);
			view = 0;
		}
	}
}
