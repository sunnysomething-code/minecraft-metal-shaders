// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import com.mojang.blaze3d.systems.RenderSystem;
import mcopt.metal.MetalShaderRegistry;
import mcopt.metal.Native;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import static org.lwjgl.system.MemoryUtil.*;

/** 1.20.1 reuses generic programs for the sky. Only the corresponding LevelRenderer draws select these stages. */
public enum BlazeSky {
	DISC("sky"), STARS("stars"), SUNRISE("sunrise_sunset"), CELESTIAL("celestial");

	final String name;
	BlazeSky(String path) { name = "minecraft:pipeline/" + path; }

	private static final String SLOTS = """
		#define MCOPT_SLOT_DynamicTransforms 12
		#define MCOPT_SLOT_Projection 13
		#define MCOPT_SLOT_Fog 14
		#define MCOPT_SLOT_Sampler0 0
		""";

	String vertex(MetalShaderRegistry.Variant variant, String original) {
		String source = variant.vertex().apply(original);
		// 1.20.1 bakes the sun/moon radius and pose into the vertices. Preserve the shader's
		// disc selection using the draw's radius in the otherwise unused ModelOffset.
		if (this == CELESTIAL)
			source = source.replace("float size = length(dt.ModelViewMat[0].xyz);", "float size = dt.ModelOffset.x;");
		// The 1.20.1 position fragment still consumes vertexDistance, even with setupNoFog().
		if (this == STARS)
			source = source.replace("struct StarsOut {", "struct StarsOut { float vertexDistance [[user(locn0)]];")
				.replace("StarsOut out;", "StarsOut out; out.vertexDistance = length(in.Position);");
		return SLOTS + source;
	}

	String fragment(MetalShaderRegistry.Variant variant, String original) {
		return variant.fragment() == null ? original : SLOTS + variant.fragment().apply(original);
	}

	void bind(long encoder, long view, long projection, float radius, Matrix4f matrix) {
		try (var stack = MemoryStack.stackPush()) {
			long transform = stack.ncalloc(16, 1, 160);
			memCopy(view, transform, 64);
			for (int i = 0; i < 4; i++) memPutFloat(transform + 64 + 20L * i, 1);
			float[] tint = RenderSystem.getShaderColor();
			for (int i = 0; i < 4; i++) memPutFloat(transform + 128 + 4L * i, tint[i]);
			memPutFloat(transform + 144, radius);
			Native.bytes(encoder, 12, transform, 160);
			long reversed = stack.nmalloc(16, 64);
			MatrixIO.read(matrix, projection);
			MatrixIO.write(ClipDepth.reversedProjection(matrix, matrix), reversed);
			Native.bytes(encoder, 13, reversed, 64);
			if (this == DISC) {
				long fog = stack.ncalloc(16, 1, 48);
				float[] color = RenderSystem.getShaderFogColor();
				for (int i = 0; i < 4; i++) memPutFloat(fog + 4L * i, color[i]);
				for (int i = 0; i < 3; i++) {
					memPutFloat(fog + 16 + 8L * i, i == 2 ? RenderSystem.getShaderFogEnd() : RenderSystem.getShaderFogStart());
					memPutFloat(fog + 20 + 8L * i, RenderSystem.getShaderFogEnd());
				}
				Native.bytes(encoder, 14, fog, 48);
			}
		}
	}
}
