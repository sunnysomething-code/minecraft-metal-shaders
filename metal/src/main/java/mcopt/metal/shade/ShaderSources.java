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
package mcopt.metal.shade;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** Original MSL assembly shared by game pipelines and standalone Metal validation. */
public final class ShaderSources {
	private ShaderSources() {}

	public static String resource(String name) {
		try (InputStream in = ShaderSources.class.getResourceAsStream("/mcopt/shade/" + name)) {
			return new String(Objects.requireNonNull(in, name).readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/**
	 * "#define MCOPT_SHADE", shade_look.metal (M2 art layer, display transform), shade_common.metal (M1), shade_clouds.metal
	 * (M3: what shaders read of the volumetric clouds), shade_m2.metal (M2 shading), shade_dims.metal (M3 sky / dimensions),
	 * the dynamic-lights module (M3, empty when off) and shade_dynlight.metal (M3: the dynamic-lights seam): what goes in front
	 * of every shaded stage.
	 */
	/**
	 * FT1.3 (Gael: far terrain at the sunset horizon dotted and oddly white): mcopt.shade.hazeEdge (true) = the final pass's
	 * haze from the 2x2 depth texels along silhouettes (not the nearest: a rim of dots against the resolved image);
	 * mcopt.shade.hazeMieG (0.5; 0.76 = M3.4) = the haze's forward lobe toward the sun (0.76 washed far terrain out to cream).
	 */
	private static String hazeDefines(boolean taa) {
		return (Boolean.parseBoolean(System.getProperty("mcopt.shade.hazeEdge", "true")) ? "#define SHADE_HAZE_EDGE 1\n" : "")
		+ "#define SHADE_HAZE_MIE_G " + Math.max(0f, Math.min(0.95f, Float.parseFloat(System.getProperty("mcopt.shade.hazeMieG", "0.5")))) + "\n"
		// (FT2.8, audit idx 96) the PCSS disc rotated per frame under TAA (-Dmcopt.shade.pcssNoise=true). Off by default: at still poses
		// it made leaves and canopy silhouettes shimmer frame to frame (pcss28-*: p4 pixels off by > 8 levels 0.08 % -> 1.23 %); FT2.7's
		// fixed pattern keeps them still
		+ (taa && Boolean.getBoolean("mcopt.shade.pcssNoise") ? "#define SHADE_PCSS_TAA 1\n" : "")
		// (FT2.8, audit idx 82) the terrain's RGSS taps only where they count (mcopt.shade.rgssGate; false = Sodium's 5 taps everywhere)
		+ (Boolean.parseBoolean(System.getProperty("mcopt.shade.rgssGate", "true")) ? "#define SHADE_RGSS_GATE 1\n" : "")
		// (v12) own terrain's RGSS as 1.1's: 4 taps at the nearest whole mip, not own's 8 across two (lake spin -0.3 ms, flight -0.5 ms;
		// shots within 0.7-1.6 of 255); -Dmcopt.shade.rgssOne=false = own's two-level blend
		+ (!"false".equals(System.getProperty("mcopt.shade.rgssOne")) ? "#define SHADE_RGSS_ONE 1\n" : "");

	}

	public static String prelude(boolean taa, String lights) {
		return "#define MCOPT_SHADE\n" + hazeDefines(taa) + resource("shade_look.metal") + "\n" + resource("shade_common.metal") + "\n" + resource("shade_clouds.metal") + "\n"
				+ resource("shade_m2.metal") + "\n"
				+ resource("shade_dims.metal") + "\n" // M3 sky / dimensions (skydims)
				+ lights // M3 dynamic lights (empty when off)
				+ resource("shade_dynlight.metal") + "\n";
	}

	public static String dynamicLights(String module, boolean colored) {
		return "#define SHADE_DYNLIGHT\n" + module + "\n"
			+ (colored ? "#define SHADE_COLOR_LIGHT\n" + resource("colorlight.metal") + "\n" : "");
	}
}
