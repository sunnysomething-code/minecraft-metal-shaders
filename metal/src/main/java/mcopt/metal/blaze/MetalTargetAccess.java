// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

public interface MetalTargetAccess {
	MetalTargets.Target mcopt$target();
	void mcopt$allocate(int width, int height);
}
