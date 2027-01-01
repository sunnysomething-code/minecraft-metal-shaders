// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud;

import java.util.jar.JarFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** Offline check with the local Create Better FPS 1.1.2 jar. No mod classes are loaded. */
public final class CreateBufferChecks {
	private static final String TARGET = "com/moepus/createbetterfps/renderer/SodiumByteBuffer.class";

	public static void main(String[] args) throws Exception {
		try (var jar = new JarFile(args[0])) {
			byte[] original = jar.getInputStream(jar.getJarEntry(TARGET)).readAllBytes();
			check(original, false, false);
			check(original, true, false);
			check(original, false, true);
		}
		System.out.println("Create dispatch, reset, scalar control and unknown writer checks passed");
	}

	private static void check(byte[] original, boolean scalar, boolean changed) {
		var type = new ClassNode();
		new ClassReader(original).accept(type, 0);
		if (changed) {
			for (var method : type.methods) {
				if (!method.name.equals("defaultRenderInto")) continue;
				for (var op : method.instructions)
					if (op instanceof MethodInsnNode call && call.name.equals("method_22916")) call.name = "unknownLight";
			}
		}
		System.setProperty("mcopt.create.scalar", Boolean.toString(scalar));
		CreateBufferPath.selectMetalPath(type);
		int fused = 0, chained = 0, reset = 0, render = 0;
		for (var method : type.methods) {
			if (!method.name.equals("defaultRenderInto") && !method.name.equals("renderInto")) continue;
			for (var op : method.instructions) {
				if (!(op instanceof MethodInsnNode call)) continue;
				switch (call.name) {
					case "renderIntoSodium" -> throw new AssertionError("Sodium dispatch still linked");
					case "defaultRenderInto" -> render++;
					case "reset" -> reset++;
					case "method_1344" -> chained++;
					case "emit" -> {
						if (!call.owner.equals("mcopt/metal/compat/CreateVertex")
								|| !call.desc.equals("(Lnet/minecraft/class_4588;DDDIFFIIFFF)V"))
							throw new AssertionError("Unexpected vertex writer");
						fused++;
					}
				}
			}
		}
		if (reset != 1 || render != 1 || fused + chained != 1 || fused != (changed || scalar ? 0 : 1))
			throw new AssertionError("Invalid dispatch for scalar=" + scalar + ", changed=" + changed);
	}
}
