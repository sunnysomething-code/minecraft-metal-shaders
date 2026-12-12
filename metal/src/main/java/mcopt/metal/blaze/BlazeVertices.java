// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import mcopt.metal.MetalBuffer;
import mcopt.metal.MetalBufferSlice;
import mcopt.metal.Native;

/** Blaze3D buffer and VAO semantics on the same Metal submission queue as textures and framebuffers. */
public final class BlazeVertices implements AutoCloseable {
	private static final int ARRAY = 34962, ELEMENT = 34963;
	private static final class Buffer {
		MetalBuffer storage;
		MetalBufferSlice.MappedView mapping;
		long lastUse;
		int refs = 1;
		void release() {
			if (--refs == 0) {
				if (mapping != null) mapping.close();
				if (storage != null) storage.close();
			}
		}
	}
	private record Pointer(Buffer buffer, int stride, long offset, int format) {}
	private record Stream(Buffer buffer, int stride, long base) {}
	private record Binding(BlazeVertexLayout layout, List<Stream> streams, int uvOffset) {}
	private static final class ArrayState {
		final Map<Integer, Pointer> pointers = new TreeMap<>();
		final java.util.BitSet enabled = new java.util.BitSet();
		Buffer indices;
		Binding binding;

		void indices(Buffer next) {
			if (next != null) next.refs++;
			if (indices != null) indices.release();
			indices = next;
		}
		void close() {
			indices(null);
			for (Pointer p : pointers.values()) p.buffer.release();
			pointers.clear(); binding = null;
		}
		Binding binding() {
			if (binding != null) return binding;
			var streams = new ArrayList<Stream>();
			var attributes = new ArrayList<BlazeVertexLayout.Attribute>();
			for (int at = enabled.nextSetBit(0); at >= 0; at = enabled.nextSetBit(at + 1)) {
				var p = Objects.requireNonNull(pointers.get(at), "Missing vertex pointer " + at);
				long base = p.offset - p.offset % p.stride;
				var stream = new Stream(p.buffer, p.stride, base);
				int index = streams.indexOf(stream);
				if (index < 0) { index = streams.size(); streams.add(stream); }
				if (index > 3) throw new IllegalArgumentException("Too many Metal vertex streams for slots 27–30");
				attributes.add(new BlazeVertexLayout.Attribute(at, index, (int)(p.offset - base), p.format));
			}
			// The native caster blit consumes interleaved float3 positions and float2 UVs.
			int uvOffset = -1;
			if (streams.size() == 1 && enabled.get(0) && enabled.get(2)) {
				var pos = pointers.get(0);
				var uv = pointers.get(2);
				long offset = uv.offset - pos.offset;
				if (pos.offset == streams.get(0).base && pos.format == 30 && uv.format == 29 && offset >= 12 && offset + 8 <= pos.stride)
					uvOffset = (int)offset;
			}
			return binding = new Binding(new BlazeVertexLayout(streams.stream().map(Stream::stride).toList(), attributes), streams, uvOffset);
		}
	}
	private final Map<Integer, Buffer> buffers = new HashMap<>();
	private final Map<Integer, ArrayState> arrays = new HashMap<>();
	private final ArrayState defaultArray = new ArrayState();
	private final MetalSubmission frames;
	private ArrayState array = defaultArray;
	private Buffer arrayBuffer;
	private int next;

	public BlazeVertices(MetalSubmission frames) { this.frames = frames; }
	public int newBuffer() { int id = next = Math.incrementExact(next); buffers.put(id, new Buffer()); return id; }
	public int newArray() { int id = next = Math.incrementExact(next); arrays.put(id, new ArrayState()); return id; }
	public void bindArray(int id) { array = id == 0 ? defaultArray : Objects.requireNonNull(arrays.get(id), "Unknown VAO " + id); }
	public void bindBuffer(int target, int id) {
		Buffer b = id == 0 ? null : Objects.requireNonNull(buffers.get(id), "Unknown buffer " + id);
		switch (target) {
			case ARRAY -> arrayBuffer = b;
			case ELEMENT -> array.indices(b);
			default -> throw new IllegalArgumentException("Unsupported Blaze3D buffer target " + target);
		}
	}
	private Buffer bound(int target) {
		var b = switch (target) {
			case ARRAY -> arrayBuffer; case ELEMENT -> array.indices;
			default -> throw new IllegalArgumentException("Unsupported Blaze3D buffer target " + target);
		};
		return Objects.requireNonNull(b, "Buffer upload requires a bound buffer");
	}
	public void data(int target, long size, ByteBuffer source) {
		Buffer b = bound(target);
		int usage = target == ARRAY ? MetalBuffer.USAGE_VERTEX : MetalBuffer.USAGE_INDEX;
		var replacement = source == null ? MetalBuffer.create(frames, usage, size) : MetalBuffer.upload(frames, usage, source);
		if (b.mapping != null) { b.mapping.close(); b.mapping = null; }
		if (b.storage != null) b.storage.close();
		b.storage = replacement; b.lastUse = 0;
	}
	public ByteBuffer map(int target, int access) {
		Buffer b = bound(target);
		if (b.mapping != null) throw new IllegalStateException("Buffer already mapped");
		if (b.lastUse > frames.completedIndex()) frames.drain();
		if (access < 35000 || access > 35002) throw new IllegalArgumentException("Unknown mapping access " + access);
		b.mapping = b.storage.map(access != 35001, access != 35000);
		return b.mapping.data();
	}
	public void unmap(int target) {
		Buffer b = bound(target);
		if (b.mapping == null) throw new IllegalStateException("Buffer is not mapped");
		b.mapping.close(); b.mapping = null;
	}
	public void deleteBuffer(int id) {
		Buffer b = buffers.remove(id);
		if (b == null) return;
		if (arrayBuffer == b) arrayBuffer = null;
		if (array.indices == b) array.indices(null);
		array.pointers.entrySet().removeIf(entry -> {
			if (entry.getValue().buffer != b) return false;
			b.release();
			return true;
		});
		array.binding = null;
		b.release();
	}
	public void deleteArray(int id) {
		var state = arrays.remove(id);
		if (state == null) return;
		if (array == state) array = defaultArray;
		state.close();
	}
	public void enable(int at, boolean on) {
		if (at < 0 || at >= 31) throw new IllegalArgumentException("Invalid Metal attribute location " + at);
		array.enabled.set(at, on); array.binding = null;
	}
	public void pointer(int at, int count, int type, boolean normalized, int stride, long offset) {
		if (stride < 0 || offset < 0) throw new IllegalArgumentException("Negative vertex stride or offset");
		var p = new Pointer(Objects.requireNonNull(arrayBuffer, "Vertex pointer requires an array buffer"),
			stride == 0 ? count * BlazeVertexLayout.scalarSize(type) : stride, offset, BlazeVertexLayout.metalFormat(type, count, normalized));
		p.buffer.refs++;
		var old = array.pointers.put(at, p);
		if (old != null) old.buffer.release();
		array.binding = null;
	}

	private static int index(ByteBuffer bytes, int i, int width) {
		return switch (width) {
			case 1 -> Byte.toUnsignedInt(bytes.get(i)); case 2 -> Short.toUnsignedInt(bytes.getShort(i * 2)); default -> bytes.getInt(i * 4);
		};
	}
	private MetalBuffer converted(Buffer indices, long offset, int count, int width, boolean fan, int outCount) {
		var dst = MetalBuffer.create(frames, MetalBuffer.USAGE_INDEX, (long)outCount * 4);
		try (var from = indices.storage.map(offset, (long)count * width, true, false); var to = dst.map(false, true)) {
			var input = from.data();
			var output = to.data().asIntBuffer();
			if (fan) {
				int first = index(input, 0, width);
				for (int i = 2; i < count; i++) output.put(first).put(index(input, i - 1, width)).put(index(input, i, width));
			} else for (int i = 0; i < count; i++) output.put(index(input, i, width));
			return dst;
		} catch (RuntimeException | Error failure) { dst.close(); throw failure; }
	}

	public void draw(BlazeProgram program, MetalTargets targets, int mode, int count, int type, long offset) {
		if (count < 0) throw new IllegalArgumentException("Negative index count");
		if (count == 0 || (mode == 6 && count < 3)) return;
		int width = switch (type) { case 5121 -> 1; case 5123 -> 2; case 5125 -> 4; default -> throw new IllegalArgumentException("Unknown index type " + type); };
		int primitive = switch (mode) {
			case 0 -> 0; case 1 -> 1; case 3 -> 2; case 4, 6 -> 3; case 5 -> 4;
			default -> throw new IllegalArgumentException("Unsupported Blaze3D primitive " + mode);
		};
		var indices = Objects.requireNonNull(array.indices, "Indexed draw requires index storage");
		Objects.checkFromIndexSize(offset, (long)width * count, indices.storage.size());
		if (indices.mapping != null) throw new IllegalStateException("Cannot draw a mapped index buffer");
		var binding = array.binding();
		int outCount = mode == 6 ? Math.multiplyExact(count - 2, 3) : count;
		boolean convert = mode == 6 || width == 1 || offset % 4 != 0 || offset / width > Integer.MAX_VALUE;
		try (var expanded = convert ? converted(indices, offset, count, width, mode == 6, outCount) : null) {
			long enc = frames.encoder();
			program.bind(enc, targets, binding.layout, primitive);
			for (int i = 0; i < binding.streams.size(); i++) {
				Stream s = binding.streams.get(i);
				if (s.buffer.mapping != null) throw new IllegalStateException("Cannot draw a mapped vertex buffer");
				Objects.checkFromIndexSize(s.base, 1, s.buffer.storage.size());
				s.buffer.lastUse = frames.recordingIndex();
				Native.vertexBuffer(enc, BlazeVertexLayout.BUFFER + i, s.buffer.storage.handle(), s.base);
			}
			indices.lastUse = frames.recordingIndex();
			Native.index(enc, expanded == null ? indices.storage.handle() : expanded.handle(), expanded != null || width == 4 ? 1 : 0);
			Native.drawIndexed(enc, outCount, 1, expanded == null ? (int)(offset / width) : 0, 0, 0);
			// 1.20.1 submits full quad batches (including sorted quads) as indexed triangles.
			if (mode == 4 && offset == 0 && count % 6 == 0 && binding.uvOffset >= 0 && targets.drawTarget().world()) {
				var tap = mcopt.metal.MetalDrawTap.listener;
				Stream stream = binding.streams.get(0);
				if (tap != null && (long)(count / 6) * 4 * stream.stride <= stream.buffer.storage.size() - stream.base)
					tap.draw(program.pipelineName(), stream.buffer.storage.handle(), stream.base, count / 6,
						stream.stride, binding.uvOffset, program.baseTexture(targets));
			}
		}
	}
	@Override public void close() {
		for (var a : arrays.values()) a.close();
		defaultArray.close();
		for (var b : buffers.values()) b.release();
		arrays.clear(); buffers.clear(); arrayBuffer = null; array = defaultArray;
	}
}
