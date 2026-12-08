// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.lwjgl.util.spvc.Spv;
import static org.lwjgl.util.spvc.Spvc.*;

/** Link by GLSL name as Blaze3D does, then assign the Metal stage inputs, varying locations and uniform slots. */
public final class BlazeShaderLayout {
	public record Uniform(String name, int scalarType, int rows, int columns, int count, int slot) {
		public boolean sampler() { return scalarType == SPVC_BASETYPE_SAMPLED_IMAGE; }
		int scalarBytes() { return scalarType == SPVC_BASETYPE_BOOLEAN ? 1 : 4; }
		int columnBytes() { return (rows == 3 ? 4 : rows) * scalarBytes(); }
		int elementBytes() { return columns * columnBytes(); }
		public int bytes() { return Math.multiplyExact(elementBytes(), count); }
	}
	private final Map<String, Integer> attributes = new LinkedHashMap<>();
	private final Map<String, Integer> varyings = new HashMap<>();
	private final Map<String, Uniform> uniforms = new LinkedHashMap<>();
	private int nextBuffer, nextSampler, nextVarying;
	public final SpirvStage.Source vertex, fragment;

	public BlazeShaderLayout(SpirvStage vs, SpirvStage fs, Map<String, Integer> attributeBindings) {
		if (vs.type() != SpirvStage.Type.VERTEX || fs.type() != SpirvStage.Type.FRAGMENT)
			throw new IllegalArgumentException("A graphics program needs vertex and fragment stages");
		attributes.putAll(attributeBindings);
		vertex = vs.translate(false, true, (compiler, stack) -> assign(vs, compiler));
		fragment = fs.translate(false, true, (compiler, stack) -> assign(fs, compiler));
	}

	public Map<String, Integer> attributes() { return Map.copyOf(attributes); }
	public Map<String, Uniform> uniforms() { return Map.copyOf(uniforms); }

	private void assign(SpirvStage stage, long compiler) {
		// OpenGL's loose scalar uniforms are OpVariable UniformConstant. SPIRV-Cross's resource-list API
		// enumerates samplers and blocks, but omits these scalars. Read their type IDs from the compiled module.
		IntBuffer words = stage.spv().asIntBuffer();
		for (int i = 5; i < words.limit(); i += words.get(i) >>> 16) {
			if ((words.get(i) & 65535) != Spv.SpvOpVariable) continue;
			int id = words.get(i + 2), storage = words.get(i + 3);
			if (storage != Spv.SpvStorageClassUniformConstant && !spvc_compiler_has_decoration(compiler, id, Spv.SpvDecorationLocation)) continue;
			String name = spvc_compiler_get_name(compiler, id);
			long type = spvc_compiler_get_type_handle(compiler, words.get(i + 1));
			int count = 1;
			for (int j = 0; j < spvc_type_get_num_array_dimensions(type); j++)
				count = Math.multiplyExact(count, spvc_type_get_array_dimension(type, j));
			int columns = spvc_type_get_columns(type);
			if (storage == Spv.SpvStorageClassUniformConstant) {
				var field = uniform(name, spvc_type_get_basetype(type), spvc_type_get_vector_size(type), columns, count);
				spvc_compiler_set_decoration(compiler, id, Spv.SpvDecorationBinding, field.slot());
			} else if (stage.type() == SpirvStage.Type.VERTEX && storage == Spv.SpvStorageClassInput) {
				int location = attributes.computeIfAbsent(name, key -> {
					int index = spvc_compiler_get_decoration(compiler, id, Spv.SpvDecorationLocation);
					while (attributes.containsValue(index)) index++;
					return index;
				});
				spvc_compiler_set_decoration(compiler, id, Spv.SpvDecorationLocation, location);
			} else if ((stage.type() == SpirvStage.Type.VERTEX && storage == Spv.SpvStorageClassOutput) ||
				(stage.type() == SpirvStage.Type.FRAGMENT && storage == Spv.SpvStorageClassInput)) {
				Integer location = varyings.get(name);
				if (location == null) {
					location = nextVarying;
					nextVarying += columns * count;
					varyings.put(name, location);
				}
				spvc_compiler_set_decoration(compiler, id, Spv.SpvDecorationLocation, location);
			}
		}
	}

	private Uniform uniform(String name, int kind, int rows, int columns, int count) {
		var old = uniforms.get(name);
		if (old != null) {
			if (old.scalarType != kind || old.rows != rows || old.columns != columns || old.count != count)
				throw new IllegalArgumentException("Incompatible stage declarations for " + name);
			return old;
		}
		int slot;
		if (kind == SPVC_BASETYPE_SAMPLED_IMAGE) {
			slot = nextSampler;
			nextSampler = Math.addExact(nextSampler, count);
			if (nextSampler > 16) throw new IllegalArgumentException("Metal sampler slot limit at " + name);
		} else {
			if (kind != SPVC_BASETYPE_FP32 && kind != SPVC_BASETYPE_INT32 && kind != SPVC_BASETYPE_UINT32 && kind != SPVC_BASETYPE_BOOLEAN)
				throw new IllegalArgumentException("Unsupported Metal uniform type " + kind + " for " + name);
			slot = nextBuffer++;
			if (slot >= 27) throw new IllegalArgumentException("Metal uniform slots overlap vertex buffers at " + name);
		}
		var field = new Uniform(name, kind, rows, columns, count, slot);
		uniforms.put(name, field);
		return field;
	}
}
