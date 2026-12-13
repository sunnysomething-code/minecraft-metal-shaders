// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.axiom;

import com.moulberry.axiom.editor.EditorUI;
import imgui.moulberry92.ImDrawData;
import imgui.moulberry92.ImVec4;
import imgui.moulberry92.type.ImInt;
import mcopt.metal.MetalBackend;
import mcopt.metal.compat.ui.MetalDrawList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Supply Axiom's ImGui backend on Metal. Axiom retains its editor, fonts, input and texture IDs. */
@Mixin(targets = "com.moulberry.axiom.editor.CustomImGuiImplGl3", remap = false)
abstract class AxiomGuiMixin {
	@Unique private MetalDrawList mcopt$ui;

	@Inject(method = "init", at = @At("HEAD"), cancellable = true)
	private void mcopt$init(CallbackInfo ci) {
		if (!MetalBackend.active()) return;
		if (mcopt$ui == null) mcopt$ui = new MetalDrawList();
		var io = EditorUI.getIO();
		io.setBackendRendererName("mcopt Metal");
		io.addBackendFlags(8); // RendererHasVtxOffset
		mcopt$fonts();
		ci.cancel();
	}

	@Unique private void mcopt$fonts() {
		var fonts = EditorUI.getIO().getFonts();
		var w = new ImInt();
		var h = new ImInt();
		var data = fonts.getTexDataAsRGBA32(w, h);
		fonts.setTexID(mcopt$ui.font(data, w.get(), h.get()));
	}

	@Inject(method = "updateFontsTexture", at = @At("HEAD"), cancellable = true)
	private void mcopt$refresh(CallbackInfo ci) {
		if (mcopt$ui == null) return;
		mcopt$fonts();
		ci.cancel();
	}

	@Inject(method = "setSampleNearest", at = @At("HEAD"), cancellable = true)
	private void mcopt$point(long id, CallbackInfo ci) {
		if (mcopt$ui == null) return;
		mcopt$ui.filter((int)id, false);
		ci.cancel();
	}

	@Inject(method = "setSampleLinear", at = @At("HEAD"), cancellable = true)
	private void mcopt$linear(long id, CallbackInfo ci) {
		if (mcopt$ui == null) return;
		mcopt$ui.filter((int)id, true);
		ci.cancel();
	}

	@Inject(method = "renderDrawData", at = @At("HEAD"), cancellable = true)
	private void mcopt$draw(ImDrawData d, CallbackInfoReturnable<Object> ci) {
		var ui = mcopt$ui;
		if (ui == null) return;
		int lists = d.getCmdListsCount();
		Object output = lists == 0 ? null : ui.begin(d.getDisplayPosX(), d.getDisplayPosY(),
			d.getDisplaySizeX(), d.getDisplaySizeY(), d.getFramebufferScaleX(), d.getFramebufferScaleY());
		ci.setReturnValue(output);
		if (output == null) return;
		var rect = new ImVec4();
		try {
			for (int i = 0; i < lists; i++) {
				if (d.getCmdListIdxBufferSize(i) == 0) continue;
				ui.vertices(d.getCmdListVtxBufferData(i), ImDrawData.sizeOfImDrawVert());
				ui.indices(d.getCmdListIdxBufferData(i), ImDrawData.sizeOfImDrawIdx());
				int count = d.getCmdListCmdBufferSize(i);
				for (int k = 0; k < count; k++) {
					d.getCmdListCmdBufferClipRect(rect, i, k);
					ui.draw((int)d.getCmdListCmdBufferTextureId(i, k), rect.x, rect.y, rect.z, rect.w,
						d.getCmdListCmdBufferElemCount(i, k), d.getCmdListCmdBufferIdxOffset(i, k),
						d.getCmdListCmdBufferVtxOffset(i, k));
				}
			}
		} finally { ui.endList(); }
	}

	@Inject(method = "dispose", at = @At("HEAD"), cancellable = true)
	private void mcopt$dispose(CallbackInfo ci) {
		if (mcopt$ui == null) return;
		if (MetalBackend.active()) mcopt$ui.close();
		mcopt$ui = null;
		ci.cancel();
	}
}
