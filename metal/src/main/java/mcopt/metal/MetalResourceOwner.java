// SPDX-License-Identifier: Apache-2.0
package mcopt.metal;

/** Render-thread ownership of native resources referenced by ordered Metal submissions. */
public interface MetalResourceOwner {
	long context();
	void afterGpuFinishes(Runnable action);

	default void releaseLater(long handle) {
		if (handle != 0) afterGpuFinishes(() -> Native.release(handle));
	}
}
