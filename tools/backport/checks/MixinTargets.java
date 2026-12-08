// SPDX-License-Identifier: Apache-2.0
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

final class MixinTargets {
	private static Object value(AnnotationNode annotation, String key) {
		if (annotation.values != null) for (int i = 0; i < annotation.values.size(); i += 2)
			if (key.equals(annotation.values.get(i))) return annotation.values.get(i + 1);
		return null;
	}

	private static ClassNode read(InputStream bytes) throws Exception {
		if (bytes == null) throw new AssertionError("Missing mapped class on classpath");
		try (bytes) {
			ClassNode node = new ClassNode();
			new ClassReader(bytes).accept(node, ClassReader.SKIP_FRAMES);
			return node;
		}
	}
	private static List<AnnotationNode> annotations(List<AnnotationNode> a, List<AnnotationNode> b) {
		var list = new ArrayList<AnnotationNode>();
		if (a != null) list.addAll(a);
		if (b != null) list.addAll(b);
		return list;
	}

	static void verify(Path root) throws Exception {
		int checked = 0;
		try (var paths = Files.walk(root.resolve("mcopt/metal/mixin"))) {
			for (Path path : paths.filter(p -> p.toString().endsWith(".class")).toList()) {
				ClassNode mixin = read(Files.newInputStream(path));
				if (!path.equals(root.resolve(mixin.name + ".class"))) continue;
				var marker = annotations(mixin.visibleAnnotations, mixin.invisibleAnnotations).stream()
					.filter(a -> a.desc.endsWith("/Mixin;")).findFirst().orElseThrow();
				var types = (List<?>) value(marker, "value");
				String target = types != null ? ((Type) types.get(0)).getInternalName()
					: ((String) ((List<?>) value(marker, "targets")).get(0)).replace('.', '/');
				ClassNode vanilla = read(MixinTargets.class.getResourceAsStream("/" + target + ".class"));
				for (var f : mixin.fields) for (var a : annotations(f.visibleAnnotations, f.invisibleAnnotations)) {
					if (a.desc.endsWith("/Shadow;")) CoreChecks.check(vanilla.fields.stream().anyMatch(v -> v.name.equals(f.name) && v.desc.equals(f.desc)), f.name);
				}
				for (var m : mixin.methods) for (var a : annotations(m.visibleAnnotations, m.invisibleAnnotations)) {
					if (a.desc.endsWith("/Accessor;")) {
						String name = (String) value(a, "value");
						Type getter = Type.getReturnType(m.desc);
						String field = (getter.equals(Type.VOID_TYPE) ? Type.getArgumentTypes(m.desc)[0] : getter).getDescriptor();
						CoreChecks.check(vanilla.fields.stream().anyMatch(v -> v.name.equals(name) && v.desc.equals(field)), name + field);
						checked++;
					}
					if (a.desc.endsWith("/Shadow;") || a.desc.endsWith("/Invoker;")) {
						String name = a.desc.endsWith("/Invoker;") ? (String)value(a, "value") : m.name;
						CoreChecks.check(vanilla.methods.stream().anyMatch(v -> v.name.equals(name) && v.desc.equals(m.desc)), name + m.desc);
						checked++;
					}
					if (!(a.desc.endsWith("/Inject;") || a.desc.endsWith("/Redirect;") || a.desc.endsWith("/ModifyVariable;"))) continue;
					for (Object selector : (List<?>)value(a, "method")) {
						var methods = vanilla.methods.stream().filter(v -> selector.equals(v.name + v.desc) || selector.equals(v.name)).toList();
						CoreChecks.check(methods.size() == 1, vanilla.name + "." + selector);
						Object ats = value(a, "at");
						for (Object node : ats instanceof List<?> list ? list : List.of(ats)) {
							var at = (AnnotationNode)node;
							if (!"INVOKE".equals(value(at, "value"))) continue;
							int hits = 0;
							for (var insn : methods.get(0).instructions) if (insn instanceof MethodInsnNode call &&
								("L" + call.owner + ";" + call.name + call.desc).equals(value(at, "target"))) {
								hits++;
								if (call.name.equals("createCapabilities")) {
									var next = insn.getNext();
									while (next.getOpcode() < 0) next = next.getNext();
									CoreChecks.check(next.getOpcode() == Opcodes.POP, "GL capabilities consumed by caller");
								}
							}
							CoreChecks.check(hits == 1, selector + " -> " + value(at, "target") + " matched " + hits);
						}
						checked++;
					}
				}
			}
		}
		CoreChecks.check(checked > 0, "No mixins verified");
		System.out.println("Verified " + checked + " targets in mapped Minecraft bytecode");
	}
}
