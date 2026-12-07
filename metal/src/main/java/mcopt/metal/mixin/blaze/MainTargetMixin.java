// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import com.mojang.blaze3d.pipeline.MainTarget;
import mcopt.metal.MetalBackend;
import mcopt.metal.blaze.MetalTargetAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MainTarget.class)
abstract class MainTargetMixin {
	@Inject(method = "createFrameBuffer(II)V", at = @At("HEAD"), cancellable = true)
	private void mcopt$allocateMain(int width, int height, CallbackInfo ci) {
		if (!MetalBackend.active()) return;
		var target = (MetalTargetAccess)(Object)this;
		try {
			target.mcopt$allocate(width, height);
		} catch (IllegalArgumentException | OutOfMemoryError first) {
			if (width == MainTarget.DEFAULT_WIDTH && height == MainTarget.DEFAULT_HEIGHT) throw first;
			try {
				target.mcopt$allocate(MainTarget.DEFAULT_WIDTH, MainTarget.DEFAULT_HEIGHT);
			} catch (RuntimeException | Error failure) {
				failure.addSuppressed(first);
				throw failure;
			}
		}
		ci.cancel();
	}
}
