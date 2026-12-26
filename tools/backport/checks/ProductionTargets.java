// SPDX-License-Identifier: Apache-2.0
import java.io.InputStream;
import java.util.*;
import java.util.jar.JarFile;
import com.google.gson.JsonParser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

/** Inspect the remapped mod against the actual intermediary game, without defining any game class. */
public final class ProductionTargets {
	private static final List<String> failures = new ArrayList<>();
	private static int checked, mixins;
	private static String context;

	private static void check(boolean ok, String label) {
		if (!ok) failures.add(context + " " + label);
		checked++;
	}

	private static ClassNode read(JarFile file, String name) throws Exception {
		var entry = file.getJarEntry(name + ".class");
		if (entry == null) throw new AssertionError("Missing " + name);
		try (InputStream bytes = file.getInputStream(entry)) {
			ClassNode node = new ClassNode();
			new ClassReader(bytes).accept(node, ClassReader.SKIP_FRAMES);
			return node;
		}
	}

	private static List<AnnotationNode> annotations(List<AnnotationNode> a, List<AnnotationNode> b) {
		var result = new ArrayList<AnnotationNode>();
		if (a != null) result.addAll(a);
		if (b != null) result.addAll(b);
		return result;
	}

	private static Object value(AnnotationNode a, String key) {
		if (a.values != null) for (int i = 0; i < a.values.size(); i += 2)
			if (key.equals(a.values.get(i))) return a.values.get(i + 1);
		return null;
	}

	private static List<?> list(Object o) { return o == null ? List.of() : o instanceof List<?> l ? l : List.of(o); }

	private static boolean sameStatic(int a, int b) { return ((a ^ b) & Opcodes.ACC_STATIC) == 0; }

	private static void audit(ClassNode mixin, ClassNode game) {
		mixins++;
		context = mixin.name.substring(mixin.name.lastIndexOf('/') + 1);
		for (var f : mixin.fields) for (var a : annotations(f.visibleAnnotations, f.invisibleAnnotations)) {
			if (a.desc.endsWith("/Shadow;"))
				check(game.fields.stream().anyMatch(v -> v.name.equals(f.name) && v.desc.equals(f.desc) && sameStatic(v.access, f.access)), "shadow " + f.name);
		}
		for (var m : mixin.methods) for (var a : annotations(m.visibleAnnotations, m.invisibleAnnotations)) {
			String label = m.name + " -> ";
			if (a.desc.endsWith("/Accessor;")) {
				Type type = Type.getReturnType(m.desc);
				String field = (type.equals(Type.VOID_TYPE) ? Type.getArgumentTypes(m.desc)[0] : type).getDescriptor();
				check(game.fields.stream().anyMatch(v -> v.name.equals(value(a,"value")) && v.desc.equals(field) && sameStatic(v.access, m.access)), label + value(a,"value") + field);
			}
			if (a.desc.endsWith("/Shadow;") || a.desc.endsWith("/Invoker;") || a.desc.endsWith("/Overwrite;")) {
				String name = a.desc.endsWith("/Invoker;") ? (String)value(a,"value") : m.name;
				boolean ctor = "<init>".equals(name);
				String desc = ctor ? Type.getMethodDescriptor(Type.VOID_TYPE, Type.getArgumentTypes(m.desc)) : m.desc;
				check(game.methods.stream().anyMatch(v -> v.name.equals(name) && v.desc.equals(desc) && (ctor || sameStatic(v.access, m.access))), label + name + desc);
			}
			for (var selector : list(value(a, "method"))) {
				var methods = game.methods.stream().filter(v -> selector.equals(v.name) || selector.equals(v.name + v.desc)).toList();
				check(!methods.isEmpty(), label + selector);
				if (methods.isEmpty()) continue;
				if (a.desc.endsWith("/Inject;")) {
					var args = Type.getArgumentTypes(m.desc);
					boolean matches = false;
					for (var target : methods) {
						var expected = Type.getArgumentTypes(target.desc);
						int n = 0;
						while (n < args.length && !args[n].getClassName().contains("callback.CallbackInfo")) n++;
						if (sameStatic(target.access, m.access) && (n == 0 || Arrays.equals(Arrays.copyOf(args, n), expected))) matches = true;
					}
					check(matches, label + selector + " callback " + m.desc);
				}
				for (var raw : list(value(a, "at"))) {
					var at = (AnnotationNode)raw;
					String kind = (String)value(at, "value"), target = (String)value(at, "target");
					if (target == null || target.isEmpty()) continue;
					int hits = 0;
					for (var method : methods) for (var insn : method.instructions) {
						if (insn instanceof MethodInsnNode call && ("L"+call.owner+";"+call.name+call.desc).equals(target)) hits++;
						if (insn instanceof FieldInsnNode field && ("L"+field.owner+";"+field.name+":"+field.desc).equals(target)) hits++;
						if (insn instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && (t.desc.equals(target) || ("L"+t.desc+";").equals(target))) hits++;
					}
					int ordinal = value(at, "ordinal") instanceof Integer i ? i : -1;
					check(hits > Math.max(ordinal, 0), label + selector + " " + kind + " " + target + " hits " + hits);
				}
			}
		}
	}

	private static void dispatch(JarFile mod, JarFile game, JarFile dh) throws Exception {
		// Run the actual packaged plugin on a fresh copy of each target. In particular
		// the APPLE variant bypasses GLxx entirely and dispatches via JNI.callPV/callV.
		var url = new java.io.File(mod.getName()).toURI().toURL();
		try (var loader = new java.net.URLClassLoader(new java.net.URL[]{url}, ProductionTargets.class.getClassLoader())) {
			var config = json(mod, "mcopt-metal.mixins.json");
			var plugin = (org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin)
				loader.loadClass(config.get("plugin").getAsString()).getConstructor().newInstance();
			int direct = 0, indirect = 0;
			for (String name : List.of("blaze.FramebufferStateMixin", "blaze.BooleanDispatchMixin", "blaze.DhDispatchMixin")) {
				String full = config.get("package").getAsString() + "." + name;
				var mixin = read(mod, full.replace('.', '/'));
				var annotation = annotations(mixin.visibleAnnotations, mixin.invisibleAnnotations).stream()
					.filter(a -> a.desc.endsWith("/Mixin;")).findFirst().orElseThrow();
				var names = new ArrayList<String>();
				for (var type : list(value(annotation, "value"))) names.add(((Type)type).getInternalName());
				for (var type : list(value(annotation, "targets"))) names.add(type.toString().replace('.', '/'));
				for (String owner : names) {
					var node = read(owner.startsWith("com/seibel/") ? dh : game, owner);
					context = owner;
					plugin.postApply(owner.replace('/', '.'), node, full, null);
					for (var method : node.methods) for (var insn : method.instructions) {
						if (!(insn instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKESTATIC) continue;
						if (call.owner.startsWith("org/lwjgl/opengl/") && call.name.matches("n?gl[A-Z].*")) direct++;
						else if (call.owner.equals("org/lwjgl/system/JNI")) indirect++;
						else continue;
						check(insn.getPrevious() instanceof MethodInsnNode guard && guard.owner.equals("mcopt/metal/MetalBackend")
							&& guard.name.equals("requireGlContext") && guard.desc.equals("(Ljava/lang/String;)V")
							&& guard.getPrevious() instanceof LdcInsnNode message && message.cst.toString().endsWith(call.name + call.desc),
							method.name + " missing dispatch check for " + call.name);
					}
				}
			}
			check(direct > 0 && indirect == 3, "expected GL dispatch and all three DH 3.4 APPLE VAO calls");
			System.out.println("Verified guarded calls in raw production targets: " + direct + " GL, " + indirect + " indirect JNI");
		}
	}

	public static void main(String[] args) throws Exception {
		try (JarFile mod = new JarFile(args[0]); JarFile mc = new JarFile(args[1]); JarFile dh = new JarFile(args[2]);
				JarFile interaction = new JarFile(args[3])) {
			dispatch(mod, mc, dh);
			var metadata = json(mod, "fabric.mod.json");
			for (var file : metadata.getAsJsonArray("mixins")) {
				var config = json(mod, file.getAsString());
				for (String key : List.of("mixins", "client")) if (config.has(key)) for (var entry : config.getAsJsonArray(key)) {
					var mixin = read(mod, (config.get("package").getAsString()+"."+entry.getAsString()).replace('.', '/'));
					var marker = annotations(mixin.visibleAnnotations, mixin.invisibleAnnotations).stream()
						.filter(a -> a.desc.endsWith("/Mixin;")).findFirst().orElseThrow();
					for (var type : list(value(marker, "value"))) {
						String name = ((Type)type).getInternalName();
						audit(mixin, read(name.equals("net/fabricmc/fabric/api/entity/FakePlayer") ? interaction : mc, name));
					}
					for (var name : list(value(marker, "targets"))) audit(mixin, read(name.toString().replace('/', '.').startsWith("com.seibel.distanthorizons.") ? dh : mc, name.toString().replace('.', '/')));
				}
			}
		}
		failures.forEach(System.err::println);
		if (!failures.isEmpty() || checked == 0) throw new AssertionError(failures.size() + " failures out of " + checked + " checks");
		System.out.println("Verified " + checked + " intermediary bytecode checks across " + mixins + " mixin targets");
	}

	private static com.google.gson.JsonObject json(JarFile mod, String path) throws Exception {
		try (var in = new java.io.InputStreamReader(mod.getInputStream(mod.getJarEntry(path)), java.nio.charset.StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(in).getAsJsonObject();
		}
	}
}
