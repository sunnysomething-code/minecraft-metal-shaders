// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud;

import java.util.Arrays;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** Version gates in HudPlugin. These fields are added to vanilla classes
 * by other mixins and are available only after their methods have merged. */
public final class WorldScratch {
	private WorldScratch() {}

	public static void consumeSpawnArguments(ClassNode type) {
		// Porting Lib captures these solely to pass them to CHECK_SPAWN.
		// The arguments are already on the operand stack at the invoke. Drop
		// the static copies before dispatch, including when a listener throws.
		for (var method : type.methods) {
			if (!method.desc.equals("(Z)Z") || (method.access & Opcodes.ACC_STATIC) == 0) continue;
			FieldInsnNode mob = null, level = null;
			for (var insn : method.instructions) {
				if (insn instanceof FieldInsnNode read && read.getOpcode() == Opcodes.GETSTATIC && read.owner.equals(type.name)) {
					if (read.name.equals("mob") && read.desc.equals("Lnet/minecraft/class_1308;")) mob = read;
					if (read.name.equals("level") && read.desc.equals("Lnet/minecraft/class_3218;")) level = read;
				}
				if (mob == null || level == null || !(insn instanceof MethodInsnNode call)
						|| !call.owner.equals("io/github/fabricators_of_create/porting_lib/entity/events/LivingEntityEvents$CheckSpawn")
						|| !call.name.equals("onCheckSpawn") || call.getOpcode() != Opcodes.INVOKEINTERFACE) continue;
				var drop = new InsnList();
				for (var field : new FieldInsnNode[]{mob, level}) {
					drop.add(new InsnNode(Opcodes.ACONST_NULL));
					drop.add(new FieldInsnNode(Opcodes.PUTSTATIC, type.name, field.name, field.desc));
				}
				method.instructions.insertBefore(call, drop);
				method.maxStack++;
				return;
			}
		}
		throw new IllegalStateException("Unexpected Porting Lib spawn callback");
	}

	public static void releaseParticles(ClassNode type) {
		var clear = type.methods.stream().filter(m -> m.name.equals("method_48015") && m.desc.equals("()V"))
			.findFirst().orElseThrow();
		var code = new InsnList();
		for (String name : new String[]{"spHeapParticles", "spKeep"}) {
			String desc = name.equals("spKeep") ? "Ljava/util/Set;" : "[Lnet/minecraft/class_703;";
			if (type.fields.stream().noneMatch(f -> f.name.equals(name) && f.desc.equals(desc)))
				throw new IllegalStateException("Unexpected Smart Particles field " + name);
			code.add(new VarInsnNode(Opcodes.ALOAD, 0));
			code.add(new FieldInsnNode(Opcodes.GETFIELD, type.name, name, desc));
		}
		code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "mcopt/compat/hud/WorldScratch", "clear",
			"([Ljava/lang/Object;Ljava/util/Set;)V", false));
		clear.instructions.insert(code);
		clear.maxStack = Math.max(2, clear.maxStack);
	}

	/** Only when the engine clears the active particle queues. Preserve the
	 * allocated workspace and the scores used for the next selection. */
	public static void clear(Object[] particles, Set<?> keep) {
		if (particles != null) Arrays.fill(particles, null);
		if (keep != null) keep.clear();
	}
}
