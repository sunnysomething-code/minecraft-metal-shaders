// SPDX-License-Identifier: Apache-2.0
package probe;

import com.mojang.blaze3d.platform.GlStateManager;
import java.nio.file.Files;
import java.nio.file.Path;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** Run only in the isolated client with current Mixin debug exports. */
public final class DispatchChecks {
	public static void check() throws Exception {
		var path = Path.of(".mixin.out/class/com/mojang/blaze3d/platform/GlStateManager.class");
		if (Files.getLastModifiedTime(path).toMillis() < ProcessHandle.current().info().startInstant().orElseThrow().toEpochMilli())
			throw new IllegalStateException("Stale Mixin output");
		var transformed = new ClassNode();
		new ClassReader(Files.readAllBytes(path)).accept(transformed, 0);
		int count = 0;
		for (var method : transformed.methods) {
			if (!method.name.equals("glGenRenderbuffers") || !method.desc.equals("()I")) continue;
			for (var insn : method.instructions) {
				if (!(insn instanceof MethodInsnNode call) || !call.owner.startsWith("org/lwjgl/opengl/")) continue;
				if (!(call.getPrevious() instanceof MethodInsnNode guard) || !guard.owner.equals("mcopt/metal/MetalBackend")
						|| !guard.name.equals("requireGlContext")) throw new AssertionError("Unguarded dispatch");
				count++;
			}
		}
		if (count != 1 || !mcopt.metal.MetalBackend.active()) throw new AssertionError("Cannot verify dispatch guard");
		for (int i = 0; i < 2; i++) {
			try {
				GlStateManager.glGenRenderbuffers();
				throw new AssertionError("Unexpected renderbuffer");
			} catch (UnsupportedOperationException expected) {
				if (!expected.getMessage().contains("GL30.glGenRenderbuffers()I")) throw expected;
				System.out.println("PROBE diagnosed " + expected.getMessage());
			}
		}
	}
}
