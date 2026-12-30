// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** VanillaBackport 1.2.2 constructs an empty BlockTintCache for a single
 * getColor(pos) on every dry foliage fallback. Its first lookup invokes
 * the supplied ToIntFunction on that same position. Keep the original
 * lambda, world and resource-pack branches, without retaining any state. */
public final class LeafTint {
	public static final String TARGET = "com.blackgear.vanillabackport.client.api.modules.falling_leaves.LeafColors";
	private static final String CACHE = "net/minecraft/class_4700";
	private static final String LOOKUP = "(Lnet/minecraft/class_2338;)I";

	private LeafTint() {}

	public static boolean directFallback(ClassNode target) {
		if (!target.name.equals(TARGET.replace('.', '/'))) return false;
		for (var method : target.methods) {
			if (!method.name.equals("getAverageDryFoliageColor") || !method.desc.equals(LOOKUP)
					|| (method.access & Opcodes.ACC_STATIC) == 0) continue;
			var code = method.instructions;
			for (var insn : code) {
				if (!(insn instanceof TypeInsnNode allocation) || allocation.getOpcode() != Opcodes.NEW
						|| !CACHE.equals(allocation.desc)) continue;
				// Match only the complete single-use sequence. Reject even intervening
				// labels so a different control-flow shape cannot enter the rewrite.
				var dup = allocation.getNext();
				if (dup == null || dup.getOpcode() != Opcodes.DUP
						|| !(dup.getNext() instanceof VarInsnNode level) || level.getOpcode() != Opcodes.ALOAD
						|| !(level.getNext() instanceof InvokeDynamicInsnNode resolver)
						|| !resolver.desc.equals("(Lnet/minecraft/class_638;)Ljava/util/function/ToIntFunction;")
						|| !(resolver.getNext() instanceof MethodInsnNode ctor) || ctor.getOpcode() != Opcodes.INVOKESPECIAL
						|| !CACHE.equals(ctor.owner) || !ctor.name.equals("<init>") || !ctor.desc.equals("(Ljava/util/function/ToIntFunction;)V")
						|| !(ctor.getNext() instanceof VarInsnNode pos) || pos.getOpcode() != Opcodes.ALOAD || pos.var != 0
						|| !(pos.getNext() instanceof MethodInsnNode get) || get.getOpcode() != Opcodes.INVOKEVIRTUAL
						|| !CACHE.equals(get.owner) || !get.name.equals("method_23770") || !get.desc.equals(LOOKUP)
						|| get.getNext() == null || get.getNext().getOpcode() != Opcodes.IRETURN) return false;
				code.remove(allocation);
				code.remove(dup);
				code.remove(ctor);
				code.set(get, new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/function/ToIntFunction",
					"applyAsInt", "(Ljava/lang/Object;)I", true));
				return true;
			}
		}
		return false;
	}
}
