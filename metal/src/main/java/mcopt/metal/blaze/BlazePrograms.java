// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import mcopt.metal.MetalResourceOwner;

/** Context-local shader and program names used by ShaderInstance, EffectInstance and the Blaze3D GL entry points. */
public final class BlazePrograms implements AutoCloseable {
	private static final class Shader {
		final SpirvStage.Type type;
		final int glType;
		String source = "", log = "";
		SpirvStage stage;
		Shader(int type) {
			glType = type;
			this.type = switch (type) {
				case 0x8B31 -> SpirvStage.Type.VERTEX;
				case 0x8B30 -> SpirvStage.Type.FRAGMENT;
				default -> throw new IllegalArgumentException("Unsupported Blaze3D shader stage " + type);
			};
		}
	}
	private static final class Program {
		final Map<String, Integer> attributes = new LinkedHashMap<>();
		Shader vertex, fragment;
		BlazeProgram executable;
		String log = "";
		boolean linked, deleted;

		void close() { if (executable != null) { executable.close(); executable = null; } }
	}
	private final BlazeStageCache stages = new BlazeStageCache(256, 8 << 20);
	private final Map<Integer, Shader> shaders = new HashMap<>();
	private final Map<Integer, Program> programs = new HashMap<>();
	private final MetalResourceOwner owner;
	private int next, active;

	public BlazePrograms(MetalResourceOwner owner) { this.owner = owner; }
	private Shader shader(int id) { return java.util.Objects.requireNonNull(shaders.get(id), "Unknown shader " + id); }
	private Program program(int id) { return java.util.Objects.requireNonNull(programs.get(id), "Unknown program " + id); }
	public int createShader(int type) { int id = next = Math.incrementExact(next); shaders.put(id, new Shader(type)); return id; }
	public void source(int id, Iterable<String> chunks) { shader(id).source = String.join("", chunks); }
	public void compile(int id) {
		var s = shader(id);
		try {
			s.stage = stages.compile(s.type, "Blaze3D-" + id, s.source);
			s.log = "";
		} catch (IllegalArgumentException error) {
			s.stage = null;
			s.log = error.getMessage();
		}
	}
	public void deleteShader(int id) { shaders.remove(id); } // Attached programs keep their Shader and SPIR-V alive.
	public int shaderParameter(int id, int parameter) {
		var s = shader(id);
		return switch (parameter) {
			case 0x8B81 -> s.stage == null ? 0 : 1; case 0x8B84 -> s.log.length() + 1;
			case 0x8B88 -> s.source.length() + 1; case 0x8B4F -> s.glType;
			default -> throw new IllegalArgumentException("Unknown shader parameter " + parameter);
		};
	}
	public String shaderLog(int id, int limit) { return clipped(shader(id).log, limit); }
	public String programLog(int id, int limit) { return clipped(program(id).log, limit); }
	private static String clipped(String value, int limit) { return value.substring(0, Math.min(value.length(), Math.max(0, limit - 1))); }

	public int createProgram() { int id = next = Math.incrementExact(next); programs.put(id, new Program()); return id; }
	public void attach(int program, int shader) {
		var p = program(program);
		var s = shader(shader);
		if (s.type == SpirvStage.Type.VERTEX) p.vertex = s;
		else p.fragment = s;
	}
	public void bindAttribute(int id, int index, String name) { program(id).attributes.put(name, index); }
	public void link(int id) {
		var p = program(id);
		try {
			if (p.vertex == null || p.vertex.stage == null || p.fragment == null || p.fragment.stage == null)
				throw new IllegalArgumentException("Program requires two successfully compiled stages");
			var executable = new BlazeProgram(owner, new BlazeShaderLayout(p.vertex.stage, p.fragment.stage, p.attributes));
			p.close();
			p.executable = executable;
			p.log = "";
			p.linked = true;
		} catch (IllegalArgumentException error) {
			p.log = error.getMessage();
			p.linked = false;
		}
	}
	public int programParameter(int id, int parameter) {
		var p = program(id);
		return switch (parameter) {
			case 0x8B82 -> p.linked ? 1 : 0; case 0x8B84 -> p.log.length() + 1;
			case 0x8B80 -> p.deleted ? 1 : 0;
			case 0x8B85 -> (p.vertex == null ? 0 : 1) + (p.fragment == null ? 0 : 1);
			default -> throw new IllegalArgumentException("Unknown program parameter " + parameter);
		};
	}
	public void name(int id, String name) {
		var p = program(id);
		if (p.linked) p.executable.name(name);
	}
	public int uniform(int id, String name) { var p = program(id); return p.linked ? p.executable.uniformLocation(name) : -1; }
	public int attribute(int id, String name) { var p = program(id); return p.linked ? p.executable.attributeLocation(name) : -1; }

	public void use(int id) {
		if (id != 0 && !program(id).linked) throw new IllegalStateException("Cannot use Metal program " + id + ": " + program(id).log);
		int old = active;
		active = id;
		if (old != 0 && old != id && program(old).deleted) programs.remove(old).close();
	}
	public BlazeProgram active() {
		if (active == 0) throw new IllegalStateException("Drawing or updating uniforms requires a linked Metal program");
		return program(active).executable;
	}
	public void deleteProgram(int id) {
		var p = programs.get(id);
		if (p == null) return;
		if (id == active) p.deleted = true;
		else programs.remove(id).close();
	}

	@Override public void close() {
		for (var p : programs.values()) p.close();
		programs.clear(); shaders.clear(); stages.clear(); active = 0;
	}
}
