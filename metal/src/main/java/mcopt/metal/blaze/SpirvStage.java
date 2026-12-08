// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.function.BiConsumer;
import java.util.regex.Pattern;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.spvc.Spv;
import org.lwjgl.util.spvc.SpvcMslResourceBinding;
import static org.lwjgl.util.shaderc.Shaderc.*;
import static org.lwjgl.util.spvc.Spvc.*;

/** The game's preprocessed GLSL and the native renderer share one SPIRV-Cross to MSL compiler. */
public final class SpirvStage {
	public enum Type { VERTEX, FRAGMENT }
	public record Source(String msl, String entry) {}
	private static final Pattern VERSION = Pattern.compile("(?m)^\\h*#\\h*version\\h+\\d+[^\\r\\n]*");
	private final Type type;
	private final ByteBuffer code;

	private SpirvStage(Type type, ByteBuffer code) {
		this.type = type;
		this.code = code;
	}

	public Type type() { return type; }
	public ByteBuffer spv() { return code.asReadOnlyBuffer().order(ByteOrder.nativeOrder()); }
	public int model() { return type == Type.VERTEX ? Spv.SpvExecutionModelVertex : Spv.SpvExecutionModelFragment; }

	public static SpirvStage compile(Type type, String name, String glsl) {
		// Preserve the shader body, including early returns. Apply the 1.20.1 clip convention to its final output.
		var version = VERSION.matcher(glsl);
		String prefix = type == Type.VERTEX ? "\n#define main mcopt_original_main\n" : "\n";
		boolean writesDepth = type == Type.FRAGMENT && Pattern.compile("\\bgl_FragDepth\\b").matcher(glsl).find();
		if (writesDepth) prefix += "#define main mcopt_original_main\n";
		String source = version.find() ? version.replaceFirst("#version 450" + prefix) : "#version 450" + prefix + glsl;
		if (type == Type.VERTEX)
			source += "\n#undef main\nvoid main(){ mcopt_original_main(); gl_Position.z = (gl_Position.w - gl_Position.z) * 0.5; }\n";
		else {
			source = source.replaceAll("\\bgl_FragCoord\\b", "(vec4(gl_FragCoord.xy, 1.0 - gl_FragCoord.z, gl_FragCoord.w))");
			if (writesDepth) source += "\n#undef main\nvoid main(){ mcopt_original_main(); gl_FragDepth = 1.0 - gl_FragDepth; }\n";
		}
		long compiler = shaderc_compiler_initialize();
		if (compiler == 0) throw new OutOfMemoryError("shaderc compiler");
		long options = 0, result = 0;
		try {
			options = shaderc_compile_options_initialize();
			if (options == 0) throw new OutOfMemoryError("shaderc options");
			shaderc_compile_options_set_target_env(options, shaderc_target_env_opengl, shaderc_env_version_opengl_4_5);
			shaderc_compile_options_set_auto_map_locations(options, true);
			shaderc_compile_options_set_auto_bind_uniforms(options, true);
			// Inline uniform reads before SPIRV-Cross can pass constant data to a thread-reference parameter.
			shaderc_compile_options_set_optimization_level(options, shaderc_optimization_level_performance);
			shaderc_compile_options_set_generate_debug_info(options); // Retain names for GLSL-by-name reflection.
			result = shaderc_compile_into_spv(compiler, source, type == Type.VERTEX ? shaderc_vertex_shader : shaderc_fragment_shader, name, "main", options);
			if (result == 0) throw new OutOfMemoryError("shaderc result");
			if (shaderc_result_get_compilation_status(result) != shaderc_compilation_status_success)
				throw new IllegalArgumentException(shaderc_result_get_error_message(result));
			ByteBuffer bytes = shaderc_result_get_bytes(result);
			return new SpirvStage(type, ByteBuffer.allocateDirect(bytes.remaining()).order(ByteOrder.nativeOrder()).put(bytes).flip());
		} finally {
			if (result != 0) shaderc_result_release(result);
			if (options != 0) shaderc_compile_options_release(options);
			shaderc_compiler_release(compiler);
		}
	}

	public Source translate(boolean pointSize, boolean useBindingDecorations, BiConsumer<Long, MemoryStack> layout) {
		try (var stack = MemoryStack.stackPush()) {
			var out = stack.callocPointer(1);
			check(0, spvc_context_create(out), "context");
			long context = out.get(0);
			try {
				var words = spv().asIntBuffer();
				check(context, spvc_context_parse_spirv(context, words, words.remaining(), out), "parse");
				check(context, spvc_context_create_compiler(context, SPVC_BACKEND_MSL, out.get(0), SPVC_CAPTURE_MODE_TAKE_OWNERSHIP, out), "compiler");
				long compiler = out.get(0);
				check(context, spvc_compiler_create_compiler_options(compiler, out), "options");
				long opts = out.get(0);
				check(context, spvc_compiler_options_set_uint(opts, SPVC_COMPILER_OPTION_MSL_VERSION, 30000), "MSL version");
				check(context, spvc_compiler_options_set_uint(opts, SPVC_COMPILER_OPTION_MSL_PLATFORM, SPVC_MSL_PLATFORM_MACOS), "platform");
				check(context, spvc_compiler_options_set_bool(opts, SPVC_COMPILER_OPTION_MSL_TEXTURE_BUFFER_NATIVE, true), "texture buffers");
				check(context, spvc_compiler_options_set_bool(opts, SPVC_COMPILER_OPTION_MSL_ENABLE_DECORATION_BINDING, useBindingDecorations), "bindings");
				if (type == Type.VERTEX) {
					check(context, spvc_compiler_options_set_bool(opts, SPVC_COMPILER_OPTION_FLIP_VERTEX_Y, true), "vertex Y");
					check(context, spvc_compiler_options_set_bool(opts, SPVC_COMPILER_OPTION_MSL_ENABLE_POINT_SIZE_BUILTIN, pointSize), "point size");
				}
				check(context, spvc_compiler_install_compiler_options(compiler, opts), "install options");
				layout.accept(compiler, stack);
				check(context, spvc_compiler_compile(compiler, out), "compile");
				return new Source(MemoryUtil.memUTF8(out.get(0)), spvc_compiler_get_cleansed_entry_point_name(compiler, "main", model()));
			} finally {
				spvc_context_destroy(context);
			}
		}
	}

	public void bind(long compiler, MemoryStack stack, int set, int binding, int slot) {
		var b = SpvcMslResourceBinding.calloc(stack);
		spvc_msl_resource_binding_init(b);
		b.stage(model()).desc_set(set).binding(binding).msl_buffer(slot).msl_texture(slot).msl_sampler(slot);
		check(0, spvc_compiler_msl_add_resource_binding(compiler, b), "resource binding");
	}

	private static void check(long context, int result, String operation) {
		if (result != SPVC_SUCCESS) throw new IllegalArgumentException("SPIRV-Cross " + operation + " failed: "
			+ (context == 0 ? result : spvc_context_get_last_error_string(context)));
	}
}
