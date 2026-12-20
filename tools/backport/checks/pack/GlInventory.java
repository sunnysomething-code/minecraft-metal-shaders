// SPDX-License-Identifier: Apache-2.0
import java.io.*;
import java.nio.file.*;
import java.util.zip.*;
import org.objectweb.asm.*;

/** Inspect actual instructions and method references in copied mods, including embedded JARs.
 * Static evidence only. Mixins, alternative backends and conditional branches affect reachability. */
public final class GlInventory {
	private static int archives, classes;
	private static void scan(InputStream input, String archive) throws IOException {
		archives++;
		try (var zip = new ZipInputStream(input)) {
			for (ZipEntry entry; (entry = zip.getNextEntry()) != null;) {
				String path = entry.getName();
				if (path.endsWith(".jar")) {
					scan(new ByteArrayInputStream(zip.readAllBytes()), archive + "!" + path);
					continue;
				}
				if (!path.endsWith(".class")) continue;
				classes++;
				var reader = new ClassReader(zip.readAllBytes());
				reader.accept(new ClassVisitor(Opcodes.ASM9) {
					public MethodVisitor visitMethod(int flags, String name, String desc, String sig, String[] exceptions) {
						return new MethodVisitor(Opcodes.ASM9) {
							int line = -1;
							public void visitLineNumber(int n, Label l) { line = n; }
							void call(String owner, String method, String type, String kind) {
								String group;
								if (owner.startsWith("org/lwjgl/opengl/")) group = "GL";
								else if (owner.equals("org/lwjgl/system/JNI")) group = "JNI";
								else if (owner.equals("org/lwjgl/glfw/GLFW") && method.matches(".*(Context|SwapBuffers|SwapInterval|GetProcAddress).*")) group = "GLFW";
								else if (owner.equals("com/mojang/blaze3d/platform/GlStateManager")) group = "STATE";
								else if (owner.equals("com/mojang/blaze3d/systems/RenderSystem")) group = "RENDER";
								else return;
								System.out.println(String.join("\t", archive, group, reader.getClassName(), name + desc,
									Integer.toString(line), kind, owner, method, type));
							}
							public void visitMethodInsn(int op, String owner, String method, String type, boolean itf) {
								call(owner, method, type, "invoke");
							}
							public void visitLdcInsn(Object value) {
								if (value instanceof Handle h) call(h.getOwner(), h.getName(), h.getDesc(), "handle");
							}
							public void visitInvokeDynamicInsn(String n, String d, Handle bsm, Object... args) {
								visitLdcInsn(bsm);
								for (Object arg : args) visitLdcInsn(arg);
							}
						};
					}
				}, ClassReader.SKIP_FRAMES);
			}
		}
	}
	public static void main(String[] args) throws IOException {
		if (args.length != 1) throw new IllegalArgumentException("Expected an isolated mods directory");
		try (var files = Files.list(Path.of(args[0]))) {
			var jars = files.filter(p -> p.toString().endsWith(".jar") && !p.endsWith("probe.jar")).sorted().toList();
			if (jars.isEmpty()) throw new IOException("Empty mods directory");
			for (var p : jars) scan(Files.newInputStream(p), p.getFileName().toString());
			System.err.printf("%d top-level JARs, %d archives, %d classes%n", jars.size(), archives, classes);
		}
	}
}
