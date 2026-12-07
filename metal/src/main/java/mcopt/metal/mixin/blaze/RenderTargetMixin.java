// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import mcopt.metal.MetalBackend;
import mcopt.metal.blaze.MetalTargetAccess;
import mcopt.metal.blaze.MetalTargets;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RenderTarget.class)
abstract class RenderTargetMixin implements MetalTargetAccess {
	@Shadow public int width, height, viewWidth, viewHeight, frameBufferId, filterMode;
	@Shadow protected int colorTextureId, depthBufferId;
	@Shadow @Final public boolean useDepth;
	@Shadow @Final private float[] clearChannels;
	@Shadow public abstract void clear(boolean osx);
	@Unique private MetalTargets.Target mcopt$storage;

	@Override
	public MetalTargets.Target mcopt$target() {
		if (mcopt$storage == null) throw new IllegalStateException("RenderTarget has no Metal attachments");
		return mcopt$storage;
	}

	@Override
	public void mcopt$allocate(int w, int h) {
		RenderSystem.assertOnRenderThreadOrInit();
		var next = MetalBackend.targets().create(useDepth, w, h);
		if (mcopt$storage != null) mcopt$storage.close();
		mcopt$storage = next;
		frameBufferId = next.framebuffer;
		colorTextureId = next.color;
		depthBufferId = next.depth;
		filterMode = next.filter;
		width = viewWidth = w;
		height = viewHeight = h;
	}

	@Inject(method = {"_resize(IIZ)V", "createBuffers(IIZ)V"}, at = @At("HEAD"), cancellable = true)
	private void mcopt$resize(int w, int h, boolean osx, CallbackInfo ci) {
		if (!MetalBackend.active()) return;
		mcopt$allocate(w, h);
		clear(osx);
		GlStateManager._bindTexture(0);
		ci.cancel();
	}

	@Inject(method = "destroyBuffers()V", at = @At("HEAD"), cancellable = true)
	private void mcopt$release(CallbackInfo ci) {
		if (!MetalBackend.active()) return;
		RenderSystem.assertOnRenderThreadOrInit();
		if (mcopt$storage != null) mcopt$storage.close();
		mcopt$storage = null;
		frameBufferId = colorTextureId = depthBufferId = -1;
		ci.cancel();
	}

	@Inject(method = "checkStatus()V", at = @At("HEAD"), cancellable = true)
	private void mcopt$status(CallbackInfo ci) {
		if (!MetalBackend.active()) return;
		var a = mcopt$target().attachments;
		if (a.color() == 0 || (useDepth && a.depth() == 0)) throw new IllegalStateException("Incomplete Metal framebuffer");
		ci.cancel();
	}

	@Inject(method = "setFilterMode(I)V", at = @At("HEAD"), cancellable = true)
	private void mcopt$filter(int filter, CallbackInfo ci) {
		if (!MetalBackend.active()) return;
		if (filter != 0x2600 && filter != 0x2601) throw new IllegalArgumentException("Unsupported framebuffer filter " + filter);
		filterMode = mcopt$target().filter = filter;
		ci.cancel();
	}

	@Inject(method = "copyDepthFrom(Lcom/mojang/blaze3d/pipeline/RenderTarget;)V", at = @At("HEAD"), cancellable = true)
	private void mcopt$copyDepth(RenderTarget source, CallbackInfo ci) {
		if (!MetalBackend.active()) return;
		RenderSystem.assertOnRenderThreadOrInit();
		mcopt$target().attachments.copyDepthFrom(((MetalTargetAccess)source).mcopt$target().attachments);
		MetalBackend.targets().bind(0x8D40, 0);
		ci.cancel();
	}

	@Inject(method = "_bindWrite(Z)V", at = @At("HEAD"), cancellable = true)
	private void mcopt$write(boolean setViewport, CallbackInfo ci) {
		if (!MetalBackend.active()) return;
		MetalBackend.targets().bind(0x8D40, frameBufferId);
		if (setViewport) GlStateManager._viewport(0, 0, viewWidth, viewHeight);
		ci.cancel();
	}

	@Inject(method = "clear(Z)V", at = @At("HEAD"), cancellable = true)
	private void mcopt$clear(boolean osx, CallbackInfo ci) {
		if (!MetalBackend.active()) return;
		RenderSystem.assertOnRenderThreadOrInit();
		var state = MetalBackend.targets();
		state.bind(0x8D40, frameBufferId);
		GlStateManager._viewport(0, 0, viewWidth, viewHeight);
		state.clearColor(clearChannels[0], clearChannels[1], clearChannels[2], clearChannels[3]);
		if (useDepth) state.clearDepth(1);
		state.clear(0x4000 | (useDepth ? 0x100 : 0));
		state.bind(0x8D40, 0);
		ci.cancel();
	}
}
