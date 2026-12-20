// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud;

import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

/** Catnip 1.0.91 uses a three-step, non-nesting mask around its own two drawing callbacks. */
public final class CatnipStencil {
	private static final String GUI = "net/minecraft/class_332";

	private static MethodInsnNode hook(String method) {
		return new MethodInsnNode(Opcodes.INVOKESTATIC, Type.getInternalName(HudState.class), method, "()V", false);
	}

	private static MethodNode find(ClassNode owner, String name) {
		return owner.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals("(L" + GUI + ";)V"))
			.findFirst().orElseThrow(() -> new IllegalStateException("Missing Catnip " + name));
	}

	public static void apply(ClassNode owner) {
		var begin = find(owner, "prepareStencil");
		var test = find(owner, "prepareElement");
		var end = find(owner, "cleanUp");
		var render = find(owner, "render");
		// Resolve flush from the original method. Only the three state changes are
		// replaced. Keep the original transform, mask geometry, content and pose.
		MethodInsnNode flush = null;
		int toggles = 0;
		for (var method : List.of(begin, test, end)) {
			for (var insn : method.instructions) {
				if (!(insn instanceof MethodInsnNode call)) continue;
				if (call.owner.equals(GUI) && call.name.equals("method_51452") && call.desc.equals("()V")) flush = call;
				if (call.owner.equals("org/lwjgl/opengl/GL11") && call.desc.equals("(I)V")
						&& (call.name.equals("glEnable") || call.name.equals("glDisable"))
						&& call.getPrevious() instanceof IntInsnNode flag && flag.operand == 0x0B90) toggles++;
			}
		}
		if (flush == null || toggles != 4) throw new IllegalStateException("Unknown Catnip stencil sequence");
		for (var method : List.of(begin, test, end)) {
			var code = method.instructions;
			code.clear();
			method.localVariables = null;
			method.tryCatchBlocks.clear();
			// Flush queued geometry under its own state before changing phases.
			code.add(new VarInsnNode(Opcodes.ALOAD, 1));
			code.add(flush.clone(null));
			code.add(hook(method == begin ? "beginMask" : method == test ? "testMask" : "endMask"));
			code.add(new InsnNode(Opcodes.RETURN));
		}
		// A failed icon or text callback must not mask the subsequent error UI.
		var start = new LabelNode();
		var handler = new LabelNode();
		for (var insn : render.instructions) {
			if (insn instanceof MethodInsnNode call && call.name.equals("prepareStencil")) {
				render.instructions.insert(insn, start);
				render.instructions.add(handler);
				render.instructions.add(new FrameNode(Opcodes.F_SAME1, 0, null, 1, new Object[]{"java/lang/Throwable"}));
				render.instructions.add(hook("endMask"));
				render.instructions.add(new InsnNode(Opcodes.ATHROW));
				render.tryCatchBlocks.add(new TryCatchBlockNode(start, handler, handler, null));
				return;
			}
		}
		throw new IllegalStateException("Missing Catnip mask scope");
	}
}
