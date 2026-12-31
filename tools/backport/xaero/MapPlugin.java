// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.maps.mixin;

import java.util.List;
import java.util.Set;
import java.util.HashSet;
import mcopt.compat.maps.MapCalls;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Only the audited map classes, never vanilla or other mods. Check the full ABI before linking. */
public final class MapPlugin implements IMixinConfigPlugin {
	private final Set<String> supported = new HashSet<>();

	public void onLoad(String name) {
		for (var method : MapCalls.class.getDeclaredMethods())
			if (method.getName().startsWith("gl")) supported.add(method.getName() + Type.getMethodDescriptor(method));
	}

	public void postApply(String name, ClassNode target, String mixin, IMixinInfo info) {
		if (!mixin.endsWith(".MapMixin")) return;
		if (target.name.endsWith("/graphics/ImprovedFramebuffer")) useMetalTargets(target);
		for (var method : target.methods) {
			var code = method.instructions;
			for (var insn : code.toArray()) {
				if (!(insn instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKESTATIC) continue;
				if (call.owner.equals("com/mojang/blaze3d/platform/GlStateManager") && call.name.equals("_texImage2D"))
					call.name = "glTexImage2D";
				else if (!call.owner.startsWith("org/lwjgl/opengl/GL")) continue;
				// Apple unified memory exposes neither of these vendor-specific VRAM counters.
				if (call.name.equals("getCapabilities") && call.getNext() instanceof FieldInsnNode field
						&& field.owner.equals("org/lwjgl/opengl/GLCapabilities")
						&& (field.name.equals("GL_NVX_gpu_memory_info") || field.name.equals("GL_ATI_meminfo"))) {
					code.remove(field);
					code.set(call, new InsnNode(Opcodes.ICONST_0));
					continue;
				}
				if (!supported.contains(call.name + call.desc))
					throw new IllegalStateException("Unsupported map operation in " + name + ": " + call.name + call.desc);
				// World Map 1.47.0 brackets its adaptive upload timer with two finishes.
				// Leave the timer, request accounting and all other fences intact.
				if (call.owner.equals("org/lwjgl/opengl/GL11") && call.name.equals("glFinish") && call.desc.equals("()V")
						&& ((target.name.equals("xaero/map/graphics/TextureUploader")
								&& method.name.equals("uploadTextures") && method.desc.equals("()V"))
							|| (target.name.equals("xaero/map/graphics/TextureUploadBenchmark")
								&& method.name.equals("post") && method.desc.equals("(I)V"))))
					call.name = "uploadTimingBoundary";
				call.owner = Type.getInternalName(MapCalls.class);
			}
		}
	}

	// The two mods override RenderTarget's allocator with an OpenGL renderbuffer implementation.
	// Inherit the production Metal allocator, status check and destructor. Keep Xaero's viewport,
	// shader texture binding and main-target backup logic, which differ from vanilla.
	private static void useMetalTargets(ClassNode node) {
		Set<String> inherited = new HashSet<>(List.of("method_1231(IIZ)V", "method_1238()V", "method_1239()V"));
		node.methods.removeIf(method -> inherited.remove(method.name + method.desc));
		if (!inherited.isEmpty()) throw new IllegalStateException("Unknown framebuffer ABI " + inherited);
		for (var method : node.methods) {
			if (method.name.equals("setFramebufferTexture") && method.desc.equals("(I)V")) {
				var code = method.instructions;
				code.clear();
				method.tryCatchBlocks.clear();
				method.localVariables = null;
				code.add(new VarInsnNode(Opcodes.ALOAD, 0));
				code.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, "field_1476", "I"));
				code.add(new VarInsnNode(Opcodes.ILOAD, 1));
				code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, Type.getInternalName(MapCalls.class), "attach", "(II)V", false));
				code.add(new VarInsnNode(Opcodes.ALOAD, 0));
				code.add(new VarInsnNode(Opcodes.ILOAD, 1));
				code.add(new FieldInsnNode(Opcodes.PUTFIELD, node.name, "field_1475", "I"));
				code.add(new InsnNode(Opcodes.RETURN));
			}
			for (var insn : method.instructions) {
				// World Map declares a second color name. Route its accesses to the inherited texture.
				if (insn instanceof FieldInsnNode field && field.owner.equals(node.name) && field.name.equals("colorTextureId"))
					field.name = "field_1475";
				if (insn instanceof MethodInsnNode call && call.owner.equals("com/mojang/blaze3d/platform/GlStateManager")
						&& call.name.equals("_texParameter") && call.desc.equals("(III)V")) {
					call.owner = Type.getInternalName(MapCalls.class);
					call.name = "glTexParameteri";
				}
			}
		}
	}

	public void preApply(String name, ClassNode target, String mixin, IMixinInfo info) {}
	public String getRefMapperConfig() { return null; }
	public boolean shouldApplyMixin(String name, String mixin) { return true; }
	public void acceptTargets(Set<String> own, Set<String> other) {}
	public List<String> getMixins() { return null; }
}
