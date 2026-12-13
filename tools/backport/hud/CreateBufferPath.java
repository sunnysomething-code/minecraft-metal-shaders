// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** Create Better FPS 1.1.2 unconditionally links Sodium before testing for a compatible writer.
 * Enter the existing defaultRenderInto path with the original arguments. Keep the shared reset. */
public final class CreateBufferPath {
	private static final String ARGS = "(Lnet/minecraft/class_4587;Lnet/minecraft/class_4588;)";
	public static void selectMetalPath(ClassNode target) {
		for (var method : target.methods) {
			if (!method.name.equals("renderInto") || !method.desc.equals(ARGS + "V")) continue;
			var code = method.instructions;
			var ops = new java.util.ArrayList<AbstractInsnNode>();
			for (var insn : code) if (insn.getOpcode() >= 0) ops.add(insn);
			if (ops.size() != 13 || !loads(ops, 0) || !loads(ops, 5)
					|| !calls(target, ops.get(3), "renderIntoSodium", ARGS + "Z")
					|| !(ops.get(4) instanceof JumpInsnNode branch) || branch.getOpcode() != Opcodes.IFNE
					|| !calls(target, ops.get(8), "defaultRenderInto", ARGS + "V")
					|| !(ops.get(9) instanceof VarInsnNode self) || self.getOpcode() != Opcodes.ALOAD || self.var != 0
					|| code.indexOf(branch.label) <= code.indexOf(ops.get(8))
					|| code.indexOf(branch.label) >= code.indexOf(ops.get(9))
					|| ops.get(11).getOpcode() != Opcodes.POP || ops.get(12).getOpcode() != Opcodes.RETURN
					|| !calls(target, ops.get(10), "reset", "()Lnet/createmod/catnip/render/SuperByteBuffer;"))
				break;
			for (int i = 0; i < 5; i++) code.remove(ops.get(i));
			return;
		}
		throw new IllegalStateException("Unrecognized Create Better FPS vertex writer dispatch");
	}

	private static boolean loads(java.util.List<AbstractInsnNode> ops, int start) {
		for (int i = 0; i < 3; i++) {
			if (!(ops.get(start + i) instanceof VarInsnNode n) || n.getOpcode() != Opcodes.ALOAD || n.var != i) return false;
		}
		return true;
	}
	private static boolean calls(ClassNode target, AbstractInsnNode op, String name, String desc) {
		return op instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKEVIRTUAL
			&& call.owner.equals(target.name) && call.name.equals(name) && call.desc.equals(desc);
	}
}
