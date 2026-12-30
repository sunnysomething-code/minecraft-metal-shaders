// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.compat.dh;

import java.util.List;
import mcopt.metal.MetalShaderRegistry;
import mcopt.metal.bindings.MetalCalls;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Compile and cache the registered DH shaders against their real Metal vertex/output formats. */
public final class DhTerrainPipelines implements AutoCloseable {
	private static final List<String> SLOTS = List.of("vertSharedUniformBlock", "vertUniqueUniformBlock", "uLightMap", "fragUniformBlock", "uBlockAtlas");
	private final long[][] pipelines = new long[3][3]; // [RGBA8/RGBA16Float/RG11B10Float][opaque/translucent/far opaque]
	private final long context;
	private boolean closed;

	public DhTerrainPipelines(long context) {
		if (context == 0) throw new IllegalArgumentException("Missing Metal device");
		this.context = context;
	}

	private long library(String source, long error) {
		// The original prelude includes sky, lighting, water and dimension code and can exceed LWJGL's thread-local stack.
		var utf8 = MemoryUtil.memUTF8(source);
		try {
			long lib = MetalCalls.mc_library_new(context, MemoryUtil.memAddress(utf8), error, 4096);
			if (lib == 0) throw new IllegalStateException("DH Metal shader: " + MemoryUtil.memUTF8(error));
			return lib;
		} finally {
			MemoryUtil.memFree(utf8);
		}
	}

	/** Prewarm all terrain pipelines during reload, before the first DH draw for this target format. */
	public void prepare(int format) {
		if (closed) throw new IllegalStateException("DH terrain renderer closed");
		pipeline(format, false, false);
		pipeline(format, true, false);
		pipeline(format, false, true);
	}

	long pipeline(int format, boolean water, boolean far) {
		if (closed) throw new IllegalStateException("DH terrain pipelines closed");
		int color = switch (format) {
			case 70 -> 0;
			case 115 -> 1;
			case 92 -> 2;
			default -> throw new IllegalArgumentException("Unexpected DH color format " + format);
		};
		int pass = water ? 1 : far ? 2 : 0;
		if (pipelines[color][pass] != 0) return pipelines[color][pass];
		String name = water ? "distanthorizons:transparent_terrain" : "distanthorizons:opaque_terrain";
		var variant = MetalShaderRegistry.get(name);
		if (variant == null || variant.vertex() == null || variant.fragment() == null || !SLOTS.containsAll(variant.required()))
			throw new IllegalStateException("Missing upstream registered terrain stages for " + name);
		String prefix = MetalShaderRegistry.slotDefines(SLOTS);
		try (var stack = MemoryStack.stackPush()) {
			long error = stack.ncalloc(1, 4096, 1), vs = 0, fs = 0;
			try {
				vs = library(prefix + variant.vertex().apply(""), error);
				String clip = far && !water ? "#define SHADE_DH_NOCLIP\n" : "";
				fs = library(prefix + clip + variant.fragment().apply(""), error);
				var desc = stack.mallocInt(37);
				DhGeometry.writeLayout(desc);
				desc.put(1).put(format).put(15).put(water ? 1 : 0);
				desc.put(4).put(5).put(0).put(1).put(5).put(0); // source alpha, one minus source alpha; additive equations
				desc.put(252).put(3).flip(); // Depth32Float; triangles
				long pso = MetalCalls.mc_pipeline_new(context, vs, MemoryUtil.memAddress(stack.UTF8(variant.vertexEntry())),
					fs, MemoryUtil.memAddress(stack.UTF8(variant.fragmentEntry())), MemoryUtil.memAddress(desc), error, 4096);
				if (pso == 0) throw new IllegalStateException("DH Metal pipeline " + name + ": " + MemoryUtil.memUTF8(error));
				return pipelines[color][pass] = pso;
			} finally {
				MetalCalls.mc_release(fs);
				MetalCalls.mc_release(vs);
			}
		}
	}

	@Override
	public void close() {
		if (closed) return;
		closed = true;
		for (long[] byPass : pipelines) for (long pso : byPass) MetalCalls.mc_release(pso);
	}
}
