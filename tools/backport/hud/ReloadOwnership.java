// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud;

import java.util.ArrayList;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

/** Intermediary-only corrections for the two version-checked reload paths. */
public final class ReloadOwnership {
	private ReloadOwnership() {}

	public static void replaceBlurInput(ClassNode type) {
		var setup = type.methods.stream().filter(m -> m.name.equals("setup") && m.desc.equals("()V"))
			.findFirst().orElseThrow();
		var code = setup.instructions;
		FieldInsnNode store = null;
		for (var insn : code) {
			if (insn instanceof FieldInsnNode field && field.getOpcode() == Opcodes.PUTFIELD
					&& field.owner.equals(type.name) && field.name.equals("input")
					&& field.desc.equals("Lnet/minecraft/class_276;")) {
				if (store != null) throw new IllegalStateException("Multiple owo blur replacements");
				store = field;
			}
		}
		if (store == null) throw new IllegalStateException("Unexpected owo blur setup");
		// Keep the current input if constructing its replacement fails. The old
		// RenderTarget goes through the regular destroyBuffers path after the swap.
		int previous = setup.maxLocals++;
		var save = new InsnList();
		save.add(new VarInsnNode(Opcodes.ALOAD, 0));
		save.add(new FieldInsnNode(Opcodes.GETFIELD, store.owner, store.name, store.desc));
		save.add(new VarInsnNode(Opcodes.ASTORE, previous));
		code.insert(save);
		var done = new LabelNode();
		var release = new InsnList();
		release.add(new VarInsnNode(Opcodes.ALOAD, previous));
		release.add(new JumpInsnNode(Opcodes.IFNULL, done));
		release.add(new VarInsnNode(Opcodes.ALOAD, previous));
		release.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/class_276", "method_1238", "()V", false));
		release.add(done);
		release.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
		code.insert(store, release);
	}

	public static void registerOnce(ClassNode type) {
		// fabric-rendering-v1 3.0.10 injects after every vanilla List.add in
		// reloadShaders. Only the last shader for each name is owned by the
		// renderer. Run the entire callback once, after the final vanilla add.
		var load = type.methods.stream().filter(m -> m.name.equals("method_34538")
			&& m.desc.equals("(Lnet/minecraft/class_5912;)V")).findFirst().orElseThrow();
		var calls = new ArrayList<MethodInsnNode>();
		for (var insn : load.instructions) {
			if (insn instanceof MethodInsnNode call && call.owner.equals(type.name)
					&& call.name.endsWith("$fabric-rendering-v1$registerShaders")
					&& call.desc.equals("(Lnet/minecraft/class_5912;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;Ljava/util/List;Ljava/util/List;)V")
					&& (call.getOpcode() == Opcodes.INVOKESPECIAL || call.getOpcode() == Opcodes.INVOKEVIRTUAL))
				calls.add(call);
		}
		// Another transformer may already have corrected the event. Leave
		// unfamiliar shapes alone, including a different set of injection sites.
		if (calls.size() != 59) {
			if (calls.size() != 1) System.err.println("[mcopt] Unexpected Fabric shader registration count " + calls.size());
			return;
		}
		for (int i = 0; i < calls.size() - 1; i++) {
			var call = calls.get(i);
			// Discard only the four reference arguments and receiver. Preserve
			// List.add, its boolean result and all surrounding mod injections.
			load.instructions.insertBefore(call, new InsnNode(Opcodes.POP2));
			load.instructions.insertBefore(call, new InsnNode(Opcodes.POP2));
			load.instructions.set(call, new InsnNode(Opcodes.POP));
		}
	}
}
