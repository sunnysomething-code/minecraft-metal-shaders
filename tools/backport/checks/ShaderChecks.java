// SPDX-License-Identifier: Apache-2.0
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mcopt.metal.MetalShaderRegistry;
import mcopt.metal.shade.ShaderSources;
import mcopt.metal.shade.dh.DhShaderSources;

public final class ShaderChecks {
	static void register() {
		String lights = ShaderSources.dynamicLights(ShaderSources.resource("dynlight.metal"), true);
		DhShaderSources.register(ShaderSources.prelude(true, lights), true);
	}

	public static void main(String[] args) throws Exception {
		register();
		String terrain = MetalShaderRegistry.slotDefines(List.of("vertSharedUniformBlock", "vertUniqueUniformBlock", "uLightMap", "fragUniformBlock", "uBlockAtlas"));
		String fade = MetalShaderRegistry.slotDefines(List.of("fragUniformBlock", "uMcColorTexture", "uDhColorTexture", "uDhDepthTexture"));
		String copy = MetalShaderRegistry.slotDefines(List.of("uCopyTexture"));
		var opaque = MetalShaderRegistry.get(DhShaderSources.PIPELINES.get(0));
		var water = MetalShaderRegistry.get(DhShaderSources.PIPELINES.get(1));
		Map<String,String> stages = new LinkedHashMap<>();
		stages.put("dh_terrain.vs.metal", terrain + opaque.vertex().apply(""));
		stages.put("dh_terrain.fs.metal", terrain + opaque.fragment().apply(""));
		stages.put("dh_terrain_water.fs.metal", terrain + water.fragment().apply(""));
		stages.put("dh_far_fade.fs.metal", fade + MetalShaderRegistry.get("distanthorizons:far_fade").fragment().apply(""));
		stages.put("dh_copy.fs.metal", copy + MetalShaderRegistry.get("distanthorizons:copy").fragment().apply(""));
		stages.put("dh_copy_hdr.fs.metal", "#define MCOPT_HDR\n" + stages.get("dh_copy.fs.metal"));
		Path out = Files.createDirectories(Path.of(args[0]));
		for (var entry : stages.entrySet()) {
			Path built = out.resolve(entry.getKey());
			Files.writeString(built, entry.getValue());
			if (args.length == 2) {
				long mismatch = Files.mismatch(built, Path.of(args[1]).resolve(entry.getKey()));
				CoreChecks.check(mismatch == -1, entry.getKey() + " differs from the upstream release at byte " + mismatch);
			}
		}
		System.out.println("Assembled " + stages.size() + " target DH stages" + (args.length == 2 ? ", byte-identical to the upstream reference" : ""));
	}
}
