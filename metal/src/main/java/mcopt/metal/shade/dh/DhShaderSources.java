/*
 * Copyright 2026 mcopt-shade contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package mcopt.metal.shade.dh;

import java.util.List;
import mcopt.metal.MetalShaderRegistry;
import mcopt.metal.shade.ShaderSources;

/** The original terrain, water, far fade and color copy variants, shared with the native DH terrain renderer. */
public final class DhShaderSources {
	public static final List<String> PIPELINES = List.of("distanthorizons:opaque_terrain", "distanthorizons:transparent_terrain");
	private DhShaderSources() {}

	public static void register(String prelude, boolean direct) {
		String defines = (Boolean.getBoolean("mcopt.shade.dh.jitter") ? "#define SHADE_DH_JITTER\n" : "") // (audit idx 109: doubles the jitter, DH already copies the jittered projection; dev only, off)
			+ (Boolean.getBoolean("mcopt.shade.dh.skyHigh") ? "#define SHADE_DH_SKY_HIGH\n" : "")
			+ (Boolean.getBoolean("mcopt.shade.dh.noclip") ? "#define SHADE_DH_NOCLIP\n" : ""); // (dev, FT2: the cost of the discard)
		String vertex = prelude + defines + ShaderSources.resource("dh_terrain.vs.metal");
		for (String name : PIPELINES) {
			// FT2.5: the translucent pipeline's water mirrors the sky (mcopt.shade.dh.water=false: lit as terrain, FT2's look)
			boolean water = name.endsWith("transparent_terrain") && !"false".equals(System.getProperty("mcopt.shade.dh.water"));
			String fragment = prelude + defines + (water ? "#define SHADE_DH_TRANSLUCENT\n" : "") + ShaderSources.resource("dh_terrain.fs.metal");
			MetalShaderRegistry.register(name, new MetalShaderRegistry.Variant(generated -> vertex, generated -> fragment,
				List.of("vertSharedUniformBlock", "vertUniqueUniformBlock", "fragUniformBlock", "uBlockAtlas", "uLightMap")));
		}
		if (direct) { // FT2: the far fade and the copy, fragment stages only (DH's full-screen vertex stage stays)
			String fade = prelude + ShaderSources.resource("dh_far_fade.fs.metal");
			String copy = prelude + ShaderSources.resource("dh_copy.fs.metal");
			MetalShaderRegistry.register("distanthorizons:far_fade", new MetalShaderRegistry.Variant(null, generated -> fade,
				List.of("fragUniformBlock", "uMcColorTexture", "uDhColorTexture", "uDhDepthTexture")));
			MetalShaderRegistry.register("distanthorizons:copy", new MetalShaderRegistry.Variant(null, generated -> copy, List.of("uCopyTexture")));
		}
	}
}
