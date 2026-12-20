// SPDX-License-Identifier: Apache-2.0
import com.google.gson.JsonParser;
import com.mojang.blaze3d.preprocessor.GlslPreprocessor;
import java.io.IOException;
import java.net.JarURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.jar.JarFile;
import mcopt.metal.MetalResourceOwner;
import mcopt.metal.blaze.BlazeProgram;
import mcopt.metal.blaze.BlazeShaderLayout;
import mcopt.metal.blaze.SpirvStage;

/** Compile installed game assets in place, including Mojang's imports. No game process or redistributed shader assets. */
public final class BlazeShaderChecks {
	static String read(JarFile jar, String path) {
		try (var in = jar.getInputStream(java.util.Objects.requireNonNull(jar.getEntry(path), path))) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException ex) { throw new java.io.UncheckedIOException(ex); }
	}

	static SpirvStage stage(JarFile jar, String dir, String name, SpirvStage.Type type, Map<String, SpirvStage> cache) {
		String path = dir + name + (type == SpirvStage.Type.VERTEX ? ".vsh" : ".fsh");
		return cache.computeIfAbsent(path, key -> {
			var preprocessor = new GlslPreprocessor() {
				@Override public String applyImport(boolean relative, String imported) {
					return read(jar, (relative ? dir : "assets/minecraft/shaders/include/") + imported);
				}
			};
			return SpirvStage.compile(type, path, String.join("", preprocessor.process(read(jar, path))));
		});
	}

	public static void main(String[] args) throws Exception {
		verify(null);
	}

	static void verify(MetalResourceOwner metal) throws IOException {
		mcopt.metal.blaze.StageCacheChecks.verify();
		var source = BlazeShaderChecks.class.getResource("/assets/minecraft/shaders/core/position.json");
		var connection = (JarURLConnection)java.util.Objects.requireNonNull(source, "mapped game assets").openConnection();
		connection.setUseCaches(false);
		int programs = 0;
		var cache = new HashMap<String, SpirvStage>();
		try (var jar = connection.getJarFile()) {
			for (var entry : java.util.Collections.list(jar.entries())) {
				String path = entry.getName();
				if (!path.matches("assets/minecraft/shaders/(core|program)/[^/]+\\.json")) continue;
				var description = JsonParser.parseString(read(jar, path)).getAsJsonObject();
				String dir = path.substring(0, path.lastIndexOf('/') + 1);
				var vs = stage(jar, dir, description.get("vertex").getAsString(), SpirvStage.Type.VERTEX, cache);
				var fs = stage(jar, dir, description.get("fragment").getAsString(), SpirvStage.Type.FRAGMENT, cache);
				var attrs = new LinkedHashMap<String, Integer>();
				if (description.has("attributes")) for (var item : description.getAsJsonArray("attributes"))
					attrs.put(item.getAsString(), attrs.size());
				var layout = new BlazeShaderLayout(vs, fs, attrs);
				CoreChecks.check(!layout.vertex.entry().isEmpty() && !layout.fragment.entry().isEmpty(), path);
				if (metal != null) {
					try (var linked = new BlazeProgram(metal, layout)) {
						for (String attr : attrs.keySet())
							CoreChecks.check(linked.attributeLocation(attr) == attrs.get(attr), path + " vertex attribute " + attr);
					} catch (IllegalArgumentException ex) {
						throw new IllegalStateException(path, ex);
					}
				}
				programs++;
			}
		}
		CoreChecks.check(programs == 89, "expected every 1.20.1 core and post program");
		System.out.println("Translated " + cache.size() + " distinct game stages and linked resource bindings for " + programs + " programs"
			+ (metal == null ? "." : ", with native Metal libraries compiled for every program."));
	}
}
