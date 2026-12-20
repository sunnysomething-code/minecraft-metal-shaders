// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import mcopt.metal.MetalBuffer;
import mcopt.metal.MetalResourceOwner;
import mcopt.metal.Native;
import mcopt.metal.bindings.MetalCalls;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import static org.lwjgl.util.spvc.Spvc.*;

/** Linked Metal libraries, uniform values and render pipeline variants of one 1.20.1 program object. */
public final class BlazeProgram implements AutoCloseable {
	private record Pipeline(BlazeVertexLayout format, int topology, BlazeRasterState.Color color, boolean depth, boolean stencil, int shaderFormat, BlazeSky sky, boolean precipitation) {}
	private record Location(Value value, int element) {}
	private static final class Value {
		final BlazeShaderLayout.Uniform field;
		final ByteBuffer data;
		final int[] units;
		MetalBuffer large;
		Value(BlazeShaderLayout.Uniform field) {
			this.field = field;
			units = field.sampler() ? new int[field.count()] : null;
			data = units == null ? ByteBuffer.allocateDirect(field.bytes()).order(ByteOrder.nativeOrder()) : null;
		}
		void dirty() { if (large != null) { large.close(); large = null; } }
	}

	private final MetalResourceOwner owner;
	private final BlazeShaderLayout layout;
	private final Map<String, Integer> attributes, names = new HashMap<>();
	private final ArrayList<Location> locations = new ArrayList<>();
	private final ArrayList<Value> values = new ArrayList<>();
	private final Map<Pipeline, Long> pipelines = new HashMap<>();
	private final long[] depths = new long[48];
	private long vertex, fragment;
	private Value baseTexture;

	String pipelineName() { return pipelineName; }
	long baseTexture(MetalTargets targets) {
		return baseTexture == null ? 0 : targets.sampledTexture(baseTexture.units[0]);
	}
	private final Map<Integer, Long> logicFragments = new HashMap<>();
	private String pipelineName = "minecraft:pipeline/effect";
	private record Variant(int format, BlazeSky sky, boolean precipitation) {}
	private final Map<Variant, Stages> worldStages = new HashMap<>();
	private record Stages(long vertex, long fragment) {}

	public void name(String name) {
		String path = name.startsWith("rendertype_") ? name.substring("rendertype_".length()) : name;
		pipelineName = "minecraft:pipeline/" + switch (path) {
			case "particle" -> "translucent_particle";
			case "entity_cutout_no_cull" -> "entity_cutout";
			case "entity_cutout" -> "entity_cutout_cull";
			case "entity_cutout_no_cull_z_offset" -> "entity_cutout_z_offset";
			case "solid", "cutout", "translucent" -> path + "_block";
			case "cutout_mipped" -> "cutout_block";
			case "translucent_moving_block", "translucent_no_crumbling" -> "translucent_block";
			case "item_entity_translucent_cull" -> "item_translucent";
			default -> path;
		};
	}

	// Adapt the pair together: per-pixel lighting needs the varyings emitted by its vertex patch.
	private Stages worldStages(Variant key) {
		var adapter = java.util.Objects.requireNonNull(mcopt.metal.MetalShaderRegistry.formatAdapter());
		int[] formats = {key.format};
		var sky = key.sky;
		String name = sky != null ? sky.name : key.precipitation ? "minecraft:pipeline/weather" : pipelineName;
		String vs = layout.vertex.msl(), fs = layout.fragment.msl();
		if (sky != null) {
			var custom = java.util.Objects.requireNonNull(mcopt.metal.MetalShaderRegistry.get(name));
			vs = sky.vertex(custom, vs);
			fs = sky.fragment(custom, fs);
		} else if (key.precipitation || name.equals("minecraft:pipeline/lightning")) {
			var custom = mcopt.metal.MetalShaderRegistry.get(name);
			if (custom != null) {
				if (custom.vertex() != null) vs = custom.vertex().apply(vs);
				if (custom.fragment() != null) fs = custom.fragment().apply(fs);
			}
		}
		// Unrecognised resource-pack shapes retain the ordinary HDR adapter.
		vs = adapter.vertex(name, vs, !vs.equals(layout.vertex.msl()), formats);
		fs = adapter.fragment(name, fs, !fs.equals(layout.fragment.msl()), formats);
		long v = vs.equals(layout.vertex.msl()) ? vertex : library(new SpirvStage.Source(vs, layout.vertex.entry()));
		try {
			long f = fs.equals(layout.fragment.msl()) ? fragment : library(new SpirvStage.Source(fs, layout.fragment.entry()));
			return new Stages(v, f);
		} catch (RuntimeException | Error failure) {
			if (v != vertex) owner.releaseLater(v);
			throw failure;
		}
	}

	public BlazeProgram(MetalResourceOwner owner, BlazeShaderLayout layout) {
		this.owner = owner;
		this.layout = layout;
		attributes = layout.attributes();
		for (var field : layout.uniforms().values()) {
			var value = new Value(field);
			values.add(value);
			if (field.sampler() && field.name().equals("Sampler0")) baseTexture = value;
			names.put(field.name(), locations.size());
			for (int i = 0; i < field.count(); i++) {
				names.put(field.name() + "[" + i + "]", locations.size());
				locations.add(new Location(value, i));
			}
		}
		vertex = library(layout.vertex);
		try { fragment = library(layout.fragment); }
		catch (RuntimeException | Error failure) { close(); throw failure; }
	}

	private long library(SpirvStage.Source stage) {
		// MSL may be much larger than LWJGL's per-thread scratch stack.
		var source = MemoryUtil.memUTF8(stage.msl());
		try (var stack = MemoryStack.stackPush()) {
			var error = stack.calloc(2048);
			long handle = Native.libraryNew(owner.context(), MemoryUtil.memAddress(source), MemoryUtil.memAddress(error), error.remaining());
			if (handle == 0) throw new IllegalArgumentException("Metal library " + stage.entry() + ": " + MemoryUtil.memUTF8(MemoryUtil.memAddress(error)));
			return handle;
		} finally { MemoryUtil.memFree(source); }
	}

	public int uniformLocation(String name) { return names.getOrDefault(name, -1); }
	public int attributeLocation(String name) { return attributes.getOrDefault(name, -1); }

	public void floats(int at, int rows, int columns, boolean transpose, FloatBuffer data) {
		if (at == -1) return;
		var loc = locations.get(at);
		var value = loc.value;
		var f = value.field;
		if (f.scalarType() != SPVC_BASETYPE_FP32 || f.rows() != rows || f.columns() != columns)
			throw new IllegalArgumentException("Wrong float upload for " + f.name());
		int elements = elements(f, loc.element, data.remaining(), rows * columns);
		value.dirty();
		for (int e = 0; e < elements; e++) {
			int src = data.position() + e * rows * columns, dst = (loc.element + e) * f.elementBytes();
			for (int c = 0; c < columns; c++) for (int r = 0; r < rows; r++)
				value.data.putFloat(dst + c * f.columnBytes() + r * 4, data.get(src + (transpose ? r * columns + c : c * rows + r)));
		}
	}

	public void integers(int at, int rows, IntBuffer data) {
		if (at == -1) return;
		var loc = locations.get(at);
		var value = loc.value;
		var f = value.field;
		if (f.scalarType() == SPVC_BASETYPE_FP32 || f.columns() != 1 || f.rows() != rows)
			throw new IllegalArgumentException("Wrong integer upload for " + f.name());
		int elements = elements(f, loc.element, data.remaining(), rows);
		value.dirty();
		for (int e = 0; e < elements; e++) for (int r = 0; r < rows; r++) {
			int word = data.get(data.position() + e * rows + r);
			int dst = (loc.element + e) * f.elementBytes() + r * f.scalarBytes();
			if (f.sampler()) value.units[loc.element + e] = word;
			else if (f.scalarType() == SPVC_BASETYPE_BOOLEAN) value.data.put(dst, (byte)(word == 0 ? 0 : 1));
			else value.data.putInt(dst, word);
		}
	}

	private static int elements(BlazeShaderLayout.Uniform field, int offset, int words, int components) {
		if (words % components != 0) throw new IllegalArgumentException("Incomplete uniform " + field.name());
		return Math.min(words / components, field.count() - offset);
	}

	private long pipeline(Pipeline p) {
		try (var stack = MemoryStack.stackPush()) {
			var d = stack.mallocInt(12 + p.format.descriptorWords());
			p.format.write(d);
			var c = p.color;
			d.put(1).put(c.format()).put(c.mask()).put(c.blend() ? 1 : 0)
				.put(c.srcRgb()).put(c.dstRgb()).put(c.equation()).put(c.srcAlpha()).put(c.dstAlpha()).put(c.equation());
			d.put(p.depth ? 252 : 0).put(p.topology).flip();
			var error = stack.calloc(2048);
			var stages = p.shaderFormat == 70 ? null : worldStages.computeIfAbsent(new Variant(p.shaderFormat, p.sky, p.precipitation), this::worldStages);
			long fs = stages == null ? fragment : stages.fragment;
			if (c.logicOp() != 0 && c.logicOp() != 0x1503)
				fs = logicFragments.computeIfAbsent(c.logicOp(), op -> library(BlazeLogic.apply(layout.fragment, op)));
			long vs = stages == null ? vertex : stages.vertex;
			long vn = MemoryUtil.memAddress(stack.UTF8(layout.vertex.entry()));
			long fn = MemoryUtil.memAddress(stack.UTF8(layout.fragment.entry()));
			long desc = MemoryUtil.memAddress(d), err = MemoryUtil.memAddress(error);
			long result = p.stencil
				? MetalCalls.mc_blaze_pipeline_new(owner.context(), vs, vn, fs, fn, desc, err, error.remaining(), 1)
				: Native.pipelineNew(owner.context(), vs, vn, fs, fn, desc, err, error.remaining());
			if (result == 0) throw new IllegalArgumentException("Cannot link Metal render pipeline: " + MemoryUtil.memUTF8(MemoryUtil.memAddress(error)));
			return result;
		}
	}

	public void bind(long encoder, MetalTargets targets, BlazeVertexLayout format, int primitive) {
		if (vertex == 0) throw new IllegalStateException("Metal program closed");
		var target = targets.drawTarget();
		var raster = targets.raster;
		boolean depth = target.depth() != 0;
		var mask = target.mask();
		var p = new Pipeline(format, primitive == 0 ? 1 : primitive < 3 ? 2 : 3, raster.color(target.colorFormat(), targets.colorMask()), depth, mask != MetalAttachments.Mask.OFF, target.shaderFormat(), targets.sky, target.world() && targets.precipitation);
		long pipeline = pipelines.computeIfAbsent(p, this::pipeline);
		int compare = raster.depthTest && depth ? raster.compare : 7;
		int write = raster.depthTest && depth && targets.depthWrite() ? 1 : 0;
		int key = mask.ordinal() * 16 + compare * 2 + write;
		if (depths[key] == 0) {
			depths[key] = mask == MetalAttachments.Mask.OFF
				? Native.depthStateNew(owner.context(), compare, write)
				: MetalCalls.mc_blaze_depth_state_new(owner.context(), compare, write, mask.ordinal());
			if (depths[key] == 0) throw new OutOfMemoryError("Metal depth state");
		}
		targets.beginDraw();
		Native.pipeline(encoder, pipeline, depths[key], raster.cull ? (raster.cullFront ? 2 : 1) : 0, raster.wireframe ? 1 : 0,
			raster.polygonOffset ? -raster.offsetUnits : 0, raster.polygonOffset ? -raster.offsetFactor : 0, primitive);
		for (Value v : values) {
			int slot = v.field.slot();
			if (v.units != null) {
				for (int i = 0; i < v.units.length; i++) Native.texture(encoder, slot + i, targets.sampledTexture(v.units[i]), targets.sampledSampler(v.units[i]));
			} else if (v.data.capacity() <= 4096) {
				Native.bytes(encoder, slot, MemoryUtil.memAddress(v.data), v.data.capacity());
			} else {
				if (v.large == null) v.large = MetalBuffer.upload(owner, MetalBuffer.USAGE_UNIFORM, v.data);
				Native.buffer(encoder, slot, v.large.handle(), 0);
			}
		}
		if (p.sky != null) p.sky.bind(encoder, matrix("ModelViewMat"), matrix("ProjMat"), targets.discRadius, targets.skyProjection);
	}

	private long matrix(String name) {
		var loc = names.get(name);
		if (loc == null) throw new IllegalStateException("Missing sky uniform " + name);
		var data = locations.get(loc).value.data;
		if (data == null || data.capacity() < 64) throw new IllegalStateException("Invalid sky matrix " + name);
		return MemoryUtil.memAddress(data);
	}

	@Override public void close() {
		for (var value : values) value.dirty();
		for (long pipeline : pipelines.values()) owner.releaseLater(pipeline);
		pipelines.clear();
		for (long depth : depths) owner.releaseLater(depth);
		java.util.Arrays.fill(depths, 0);
		for (var stages : worldStages.values()) {
			if (stages.vertex != vertex) owner.releaseLater(stages.vertex);
			if (stages.fragment != fragment) owner.releaseLater(stages.fragment);
		}
		worldStages.clear();
		for (long handle : logicFragments.values()) owner.releaseLater(handle);
		logicFragments.clear();
		owner.releaseLater(vertex); owner.releaseLater(fragment);
		vertex = fragment = 0;
	}
}
