// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.compat.ui;

import com.mojang.blaze3d.pipeline.TextureTarget;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashSet;
import mcopt.metal.MetalBackend;
import mcopt.metal.MetalBuffer;
import mcopt.metal.Native;
import mcopt.metal.bindings.MetalCalls;
import mcopt.metal.blaze.TexturePixels;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Indexed UI lists with a top-left origin. The target uses the same orientation as a Blaze3D framebuffer. */
public final class MetalDrawList implements AutoCloseable {
	private static final String SOURCE = """
		#include <metal_stdlib>
		using namespace metal;
		struct Vertex { packed_float2 pos, uv; uchar4 tint; };
		struct Out { float4 position [[position]]; float2 uv; half4 color; };
		vertex Out guiVertex(uint i [[vertex_id]], const device Vertex *v [[buffer(27)]], constant float4 &view [[buffer(0)]]) {
			float2 p = (float2(v[i].pos) - view.xy) * view.zw;
			return {float4(p - 1.0, 0.0, 1.0), float2(v[i].uv), half4(v[i].tint) / 255.0h};
		}
		fragment half4 guiPixel(Out in [[stage_in]], texture2d<half> t [[texture(0)]], sampler s [[sampler(0)]]) {
			return in.color * t.sample(s, in.uv);
		}
		""";

	private final HashSet<Integer> nearest = new HashSet<>();
	private TextureTarget target;
	private long pipeline, depth, point, linear;
	private int atlas, width, height;
	private float ox, oy, sx, sy;
	private MetalBuffer vertices, indices;
	private int indexCount;
	private boolean logged;

	public void filter(int id, boolean smooth) {
		if (smooth) nearest.remove(id);
		else nearest.add(id);
	}

	public int font(ByteBuffer pixels, int w, int h) {
		if (!pixels.isDirect() || (long)w * h * 4 > pixels.remaining()) throw new IllegalArgumentException("Invalid UI atlas");
		var targets = MetalBackend.targets();
		if (atlas == 0) atlas = targets.newImage();
		var image = targets.image(atlas);
		image.allocate(6408, w, h, 0);
		image.upload(0, 0, 0, w, h, 6408, 5121, MemoryUtil.memAddress(pixels), new TexturePixels());
		return atlas;
	}

	private void prepare(MemoryStack stack) {
		long ctx = MetalBackend.context(), err = stack.ncalloc(1, 4096, 1);
		long lib = Native.libraryNew(ctx, MemoryUtil.memAddress(stack.UTF8(SOURCE)), err, 4096);
		if (lib == 0) throw new IllegalStateException(MemoryUtil.memUTF8(err));
		try {
			var desc = stack.ints(0, 0, 1, 70, 15, 1, 4, 5, 0, 1, 5, 0, 0, 3);
			pipeline = Native.pipelineNew(ctx, lib, MemoryUtil.memAddress(stack.UTF8("guiVertex")),
				lib, MemoryUtil.memAddress(stack.UTF8("guiPixel")), MemoryUtil.memAddress(desc), err, 4096);
			if (pipeline == 0) throw new IllegalStateException(MemoryUtil.memUTF8(err));
			depth = Native.depthStateNew(ctx, 7, 0);
			point = MetalCalls.mc_sampler_new(ctx, 0, 0, 0, 0, 0, 1, 0);
			linear = MetalCalls.mc_sampler_new(ctx, 0, 0, 1, 1, 0, 1, 0);
			if (depth == 0 || point == 0 || linear == 0) throw new IllegalStateException("Cannot allocate UI states");
		} finally { MetalCalls.mc_release(lib); }
	}

	public Object begin(float x, float y, float w, float h, float scaleX, float scaleY) {
		ox = x; oy = y; sx = scaleX; sy = scaleY;
		width = (int)(w * sx); height = (int)(h * sy);
		if (width < 1 || height < 1) return null;
		if (target == null) target = new TextureTarget(width, height, false, false);
		else if (target.width != width || target.height != height) target.resize(width, height, false);
		try (var stack = MemoryStack.stackPush()) {
			if (pipeline == 0) prepare(stack);
			long enc = MetalBackend.encoder();
			MetalBackend.targets().attachments(target.frameBufferId).begin(true, 0, 0, 0, 0, false, 1);
			MetalCalls.mc_blaze_viewport(enc, 0, 0, width, height);
			Native.pipeline(enc, pipeline, depth, 0, 0, 0, 0, 3);
			Native.bytes(enc, 0, MemoryUtil.memAddress(stack.floats(x, y, 2f/w, 2f/h)), 16);
		}
		return target;
	}

	// imgui-java reuses a single staging buffer. Consume the vertices before requesting indices.
	public void vertices(ByteBuffer v, int stride) {
		if (stride != 20 || v.remaining() % stride != 0) throw new IllegalArgumentException("Unknown UI vertex layout");
		endList();
		vertices = MetalBuffer.upload(MetalBackend.submission(), MetalBuffer.USAGE_VERTEX, v);
	}

	public void indices(ByteBuffer ix, int indexBytes) {
		if (indexBytes != 2 && indexBytes != 4) throw new IllegalArgumentException("Unknown UI index layout");
		var frames = MetalBackend.submission();
		// Metal index offsets must be aligned. A 16-bit list may start a command on an odd index.
		indexCount = ix.remaining() / indexBytes;
		indices = MetalBuffer.create(frames, MetalBuffer.USAGE_INDEX, indexCount * 4);
		try (var view = indices.map(false, true)) {
			var dst = view.data().order(ByteOrder.nativeOrder());
			if (indexBytes == 4) dst.put(ix.duplicate());
			else {
				var shorts = ix.duplicate().order(ByteOrder.nativeOrder()).asShortBuffer();
				while (shorts.hasRemaining()) dst.putInt(Short.toUnsignedInt(shorts.get()));
			}
		}
		Native.vertexBuffer(frames.encoder(), 27, vertices.handle(), 0);
		Native.index(frames.encoder(), indices.handle(), 1);
	}

	public void draw(int texture, float left, float top, float right, float bottom, int count, int first, int base) {
		int x = Math.max(0, (int)((left - ox) * sx)), y = Math.max(0, (int)((top - oy) * sy));
		int r = Math.min(width, (int)Math.ceil((right - ox) * sx)), b = Math.min(height, (int)Math.ceil((bottom - oy) * sy));
		if (r <= x || b <= y || count == 0) return;
		java.util.Objects.checkFromIndexSize(first, count, indexCount);
		long enc = MetalBackend.encoder();
		Native.scissor(enc, x, height - b, r - x, b - y);
		Native.texture(enc, 0, MetalBackend.targets().texture(texture), nearest.contains(texture) ? point : linear);
		Native.drawIndexed(enc, count, 1, first, base, 0);
		if (!logged) {
			logged = true;
			System.out.println("[mcopt] Metal UI indexed draw, " + count + " indices");
		}
	}

	public void endList() {
		if (vertices != null) vertices.close();
		if (indices != null) indices.close();
		vertices = indices = null;
	}

	@Override public void close() {
		endList();
		if (atlas != 0) MetalBackend.targets().deleteImage(atlas);
		if (target != null) target.destroyBuffers();
		for (long handle : new long[]{pipeline, depth, point, linear})
			if (handle != 0) MetalBackend.submission().releaseLater(handle);
		nearest.clear();
		pipeline = depth = point = linear = 0;
		atlas = 0;
		target = null;
	}
}
