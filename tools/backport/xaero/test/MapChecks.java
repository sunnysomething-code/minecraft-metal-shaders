// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.maps;

import java.io.*;
import java.util.*;
import java.util.jar.*;
import mcopt.compat.maps.mixin.MapPlugin;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;
import static mcopt.compat.maps.MapCalls.*;

/** Exercise redirect descriptors on the supplied production mods without classloading them. */
public final class MapChecks {
	private static final MapPlugin plugin = new MapPlugin();
	private static final Set<String> pending = new TreeSet<>();
	private static final Set<String> seen = new HashSet<>();
	private static int calls;
	private static final List<String> timingSites = new ArrayList<>();

	private static void inspect(InputStream stream) throws IOException {
		try (var jar = new JarInputStream(stream)) {
			for (JarEntry e; (e = jar.getNextJarEntry()) != null;) {
				String path = e.getName();
				if (path.startsWith("META-INF/jars/xaerolib") && path.endsWith(".jar"))
					inspect(new ByteArrayInputStream(jar.readAllBytes()));
				if (!path.startsWith("xaero/") || !path.endsWith(".class") || !seen.add(path)) continue;
				ClassNode node = new ClassNode();
				new ClassReader(jar.readAllBytes()).accept(node, ClassReader.SKIP_DEBUG);
				String name = node.name.replace('/', '.');
				if (pending.remove(name)) plugin.postApply(name, node, "mcopt.compat.maps.mixin.MapMixin", null);
				for (var method : node.methods) for (var insn : method.instructions) {
					if (insn instanceof MethodInsnNode call) {
						if (call.owner.startsWith("org/lwjgl/opengl/"))
							throw new AssertionError("Untranslated call " + name + "." + method.name + " -> " + call.name);
						if (call.owner.equals("mcopt/compat/maps/MapCalls")) {
							calls++;
							if (call.name.equals("uploadTimingBoundary")) {
								assert call.desc.equals("()V");
								timingSites.add(name + "." + method.name + method.desc);
							}
						}
					}
				}
			}
		}
	}

	public static void main(String[] args) throws IOException {
		int pixel = 0x67452301;
		assert rgba(pixel, 32821, false) == 0x01674523;
		assert rgba(pixel, 33639, true) == 0x67012345;
		for (int type : new int[]{32821, 33639}) assert rgba(rgba(pixel, type, false), type, true) == pixel;
		int id = glGenBuffers(), target = 35051;
		glBindBuffer(target, id);
		glBufferData(target, 24, 35041);
		glMapBuffer(target, 35000).putInt(16, pixel);
		assert glMapBuffer(target, 35000) == null && glGetError() == 1282;
		assert glUnmapBuffer(target);
		assert glMapBuffer(target, 35000, 20, null).getInt(16) == pixel;
		assert glUnmapBuffer(target);
		assert glMapBuffer(target, 35000, 25, null) == null && glGetError() == 1281;
		glDeleteBuffers(id);
		assert glGetError() == 0;

		ClassNode marker = new ClassNode();
		try (var in = MapChecks.class.getResourceAsStream("mixin/MapMixin.class")) {
			new ClassReader(in).accept(marker, 0);
		}
		for (var a : marker.invisibleAnnotations)
			if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;"))
				for (Object entry : (List<?>)a.values.get(a.values.indexOf("targets") + 1)) pending.add((String)entry);
		int targets = pending.size();
		plugin.onLoad("mcopt.compat.maps.mixin");
		for (String file : args) inspect(new FileInputStream(file));
		if (timingSites.size() != 2 || !timingSites.contains("xaero.map.graphics.TextureUploader.uploadTextures()V")
				|| !timingSites.contains("xaero.map.graphics.TextureUploadBenchmark.post(I)V"))
			throw new AssertionError("Unexpected map timing sites " + timingSites);
		if (calls == 0 || !pending.isEmpty()) throw new AssertionError("Missing targets " + pending);
		System.out.println("Verified map transfers and " + calls + " redirects in " + targets + " targets");
	}
}
