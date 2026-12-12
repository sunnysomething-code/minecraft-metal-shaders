// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import com.mojang.blaze3d.platform.GlStateManager;
import mcopt.metal.MetalBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import mcopt.metal.blaze.ClipDepth;

@Mixin(GlStateManager.class)
public abstract class RasterStateMixin {

	@Inject(method = "_depthFunc(I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$depthFunc(int func, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.compare = ClipDepth.compare(func);
		callback.cancel();
	}

	@Inject(method = "_blendFunc(II)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$blendFunc(int src, int dst, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.blendFunc(src, dst, src, dst);
		callback.cancel();
	}

	@Inject(method = "_blendFuncSeparate(IIII)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$blendFuncSeparate(int src, int dst, int srcAlpha, int dstAlpha, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.blendFunc(src, dst, srcAlpha, dstAlpha);
		callback.cancel();
	}

	@Inject(method = "glBlendFuncSeparate(IIII)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$glBlendFuncSeparate(int src, int dst, int srcAlpha, int dstAlpha, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.blendFunc(src, dst, srcAlpha, dstAlpha);
		callback.cancel();
	}

	@Inject(method = "_blendEquation(I)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$blendEquation(int op, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.equation(op);
		callback.cancel();
	}

	@Inject(method = "_polygonMode(II)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$polygonMode(int face, int mode, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		if (face != 1032 || (mode != 6913 && mode != 6914)) throw new IllegalArgumentException("Unsupported Metal polygon mode " + mode);
		MetalBackend.targets().raster.wireframe = mode == 6913;
		callback.cancel();
	}

	@Inject(method = "_polygonOffset(FF)V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$polygonOffset(float factor, float units, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.offsetFactor = factor;
		MetalBackend.targets().raster.offsetUnits = units;
		callback.cancel();
	}

	@Inject(method = "_enableDepthTest()V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$enableDepthTest(CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.depthTest = true;
		callback.cancel();
	}

	@Inject(method = "_disableDepthTest()V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$disableDepthTest(CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.depthTest = false;
		callback.cancel();
	}

	@Inject(method = "_enableBlend()V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$enableBlend(CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.blend = true;
		callback.cancel();
	}

	@Inject(method = "_disableBlend()V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$disableBlend(CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.blend = false;
		callback.cancel();
	}

	@Inject(method = "_enableCull()V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$enableCull(CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.cull = true;
		callback.cancel();
	}

	@Inject(method = "_disableCull()V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$disableCull(CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.cull = false;
		callback.cancel();
	}

	@Inject(method = "_enablePolygonOffset()V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$enablePolygonOffset(CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.polygonOffset = true;
		callback.cancel();
	}

	@Inject(method = "_disablePolygonOffset()V", at = @At("HEAD"), cancellable = true)
	private static void mcopt$disablePolygonOffset(CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.polygonOffset = false;
		callback.cancel();
	}

	@Inject(method = "_enableColorLogicOp", at = @At("HEAD"), cancellable = true)
	private static void mcopt$enableLogic(CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.colorLogic = true;
		callback.cancel();
	}

	@Inject(method = "_disableColorLogicOp", at = @At("HEAD"), cancellable = true)
	private static void mcopt$disableLogic(CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().raster.colorLogic = false;
		callback.cancel();
	}

	@Inject(method = "_logicOp", at = @At("HEAD"), cancellable = true)
	private static void mcopt$logicOp(int op, CallbackInfo callback) {
		if (!MetalBackend.active()) return;
		if (op < 0x1500 || op > 0x150f) throw new IllegalArgumentException("Unknown color logic operation " + op);
		MetalBackend.targets().raster.logicOp = op;
		callback.cancel();
	}
}
