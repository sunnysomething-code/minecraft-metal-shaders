// SPDX-License-Identifier: Apache-2.0
// Offline compatibility check against the installed VanillaBackport JAR.
import java.util.jar.JarFile;
import mcopt.compat.hud.LeafTint;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.*;

public final class LeafTintCheck {
	public static void main(String[] args) throws Exception {
		ClassNode type = new ClassNode();
		try (var mod = new JarFile(args[0])) {
			var entry = mod.getJarEntry(LeafTint.TARGET.replace('.', '/') + ".class");
			new ClassReader(mod.getInputStream(entry)).accept(type, 0);
		}
		var method = type.methods.stream().filter(m -> m.name.equals("getAverageDryFoliageColor")).findFirst().orElseThrow();
		MethodInsnNode lookup = null;
		for (var op : method.instructions)
			if (op instanceof MethodInsnNode call && call.name.equals("method_23770")) lookup = call;
		if (lookup == null) throw new AssertionError("Expected one-shot lookup");
		var size = method.instructions.size();
		lookup.name = "unexpected";
		if (LeafTint.directFallback(type) || method.instructions.size() != size)
			throw new AssertionError("Changed an unfamiliar lookup");
		lookup.name = "method_23770";
		if (!LeafTint.directFallback(type) || LeafTint.directFallback(type))
			throw new AssertionError("Expected exactly one rewrite");
		int apply = 0, overrides = 0, resolvers = 0;
		for (var op : method.instructions) {
			if (op instanceof TypeInsnNode allocation && allocation.desc.equals("net/minecraft/class_4700"))
				throw new AssertionError("One-shot cache left in fallback");
			if (op instanceof InvokeDynamicInsnNode) resolvers++;
			if (op instanceof MethodInsnNode call) {
				if (call.name.equals("applyAsInt")) apply++;
				if (call.name.equals("getColorForBiome")) overrides++;
			}
		}
		new Analyzer<>(new BasicVerifier()).analyze(type.name, method);
		if (apply != 1 || overrides != 1 || resolvers != 1) throw new AssertionError("Unexpected tint dispatch");
		System.out.println("Verified original resolver, biome override, stack, repeated and unmatched transforms");
	}
}
