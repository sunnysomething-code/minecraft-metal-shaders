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
			if (!Boolean.getBoolean("mcopt.create.scalar")
					&& CreateBufferPath.class.getResource("/mcopt/metal/compat/CreateVertex.class") != null)
				fuseVertex(target);
			return;
		}
		throw new IllegalStateException("Unrecognized Create Better FPS vertex writer dispatch");
	}

	// In 1.1.2 the final chain is straight-line and loads its arguments from
	// locals and two vectors. Keep the argument loads. A branch or a different
	// call in this sequence must leave the original path intact.
	private static void fuseVertex(ClassNode target) {
		String consumer = "net/minecraft/class_4588";
		String result = "L" + consumer + ";";
		String[] names = {"method_22912", "method_39415", "method_22913", "method_22922",
				"method_22916", "method_22914", "method_1344"};
		String[] types = {"(DDD)", "(I)", "(FF)", "(I)", "(I)", "(FFF)", "()"};
		for (var method : target.methods) {
			if (!method.name.equals("defaultRenderInto") || !method.desc.equals(ARGS + "V")) continue;
			var calls = new java.util.ArrayList<MethodInsnNode>();
			for (var insn : method.instructions) {
				if (insn instanceof MethodInsnNode call && call.owner.equals(consumer)) {
					int i = calls.size();
					if (i >= names.length || call.getOpcode() != Opcodes.INVOKEINTERFACE || !call.name.equals(names[i])
							|| !call.desc.equals(types[i] + (i == names.length - 1 ? "V" : result))) return;
					calls.add(call);
				} else if (!calls.isEmpty() && calls.size() < names.length) {
					switch (insn.getOpcode()) {
						case Opcodes.ILOAD, Opcodes.FLOAD, Opcodes.GETSTATIC, Opcodes.GETFIELD -> {}
						default -> { return; }
					}
				}
			}
			if (calls.size() != names.length) return;
			for (int i = 0; i < names.length - 1; i++) method.instructions.remove(calls.get(i));
			method.instructions.set(calls.get(names.length - 1), new MethodInsnNode(Opcodes.INVOKESTATIC,
					"mcopt/metal/compat/CreateVertex", "emit", "(" + result + "DDDIFFIIFFF)V", false));
			method.maxStack = Math.max(method.maxStack, 15);
			return;
		}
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
