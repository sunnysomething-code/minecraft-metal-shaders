// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin;

import java.util.List;
import java.util.Set;
import mcopt.metal.DhCompat;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Check residual GL dispatch after the Metal mixins have installed their redirects.
 * A call-site check also sees already-bound LWJGL methods. No native pointers are patched. */
public final class GlDispatchPlugin implements IMixinConfigPlugin {
	public void onLoad(String name) {}
	public String getRefMapperConfig() { return null; }
	public List<String> getMixins() { return null; }
	public void acceptTargets(Set<String> own, Set<String> others) {}
	public boolean shouldApplyMixin(String target, String mixin) {
		if (mixin.endsWith(".FakePlayerLifecycleMixin"))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("fabric-events-interaction-v0")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("0.6.6+13a40c6677")).orElse(false);
		return !mixin.endsWith(".DhDispatchMixin") || "3.4.0".equals(DhCompat.version());
	}
	public void preApply(String name, ClassNode target, String mixin, IMixinInfo info) {}
	public void postApply(String name, ClassNode target, String mixin, IMixinInfo info) {
		if (!mixin.endsWith(".FramebufferStateMixin") && !mixin.endsWith(".BackendInfoMixin")
				&& !mixin.endsWith(".TextureUtilMixin") && !mixin.endsWith(".GlDebugMixin")
				&& !mixin.endsWith(".BooleanDispatchMixin") && !mixin.endsWith(".DhDispatchMixin")) return;
		protect(target);
	}

	public static void protect(ClassNode target) {
		boolean appleVao = target.name.equals("com/seibel/distanthorizons/lwjgl/lwjgl3/LWJGL3Service$VAOMode$3");
		for (var method : target.methods) {
			boolean changed = false;
			for (var insn : method.instructions) {
				if (!(insn instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKESTATIC) continue;
				boolean gl = call.owner.startsWith("org/lwjgl/opengl/") && (call.name.startsWith("gl") || call.name.startsWith("ngl"));
				boolean apple = appleVao && call.owner.equals("org/lwjgl/system/JNI")
					&& (call.name.equals("callPV") || call.name.equals("callV"));
				if (!gl && !apple) continue;
				// The original arguments stay on the stack. This check runs only on a
				// path about to call GL, never on a successful Metal redirect.
				var guard = new InsnList();
				guard.add(new LdcInsnNode(target.name + "." + method.name + " -> " + call.owner + "." + call.name + call.desc));
				guard.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "mcopt/metal/MetalBackend",
					"requireGlContext", "(Ljava/lang/String;)V", false));
				method.instructions.insertBefore(call, guard);
				changed = true;
			}
			if (changed) method.maxStack++;
		}
	}
}
