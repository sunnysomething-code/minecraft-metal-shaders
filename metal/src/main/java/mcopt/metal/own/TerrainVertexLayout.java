package mcopt.metal.own;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryUtil;

/** 1.20.1 BLOCK ends with a packed normal and padding. The original Metal Vtx ends at UV2. */
public final class TerrainVertexLayout {
	public static final int STRIDE = 32;
	private static final int METAL_STRIDE = 28;
	private static final ThreadLocal<ByteBuffer> SCRATCH = new ThreadLocal<>();

	private TerrainVertexLayout() {}

	// 1.20.1 LightTexture.block/sky return levels (0..15). Average and compare the
	// actual UV2 coordinates (0..240) to retain fractional light at fluid corners.
	public static int blockUv(int packed) { return packed & 0xffff; }
	public static int skyUv(int packed) { return packed >>> 16; }

	static int withEmission(int packed, int level) {
		int emission = level << 4;
		return blockUv(packed) < emission ? (packed & 0xffff0000) | emission : packed;
	}

	/** The sorted 1.20.1 index list has six unsigned indices per quad, including index-only resorts. */
	public static void writeOrder(ByteBuffer indices, int count, long dst) {
		if (count <= 0 || !indices.isDirect() || (indices.remaining() != 12L * count && indices.remaining() != 24L * count))
			throw new IllegalArgumentException("Invalid translucent index batch");
		boolean small = indices.remaining() == 12L * count;
		long src = MemoryUtil.memAddress(indices);
		for (int q = 0; q < count; q++) {
			int first = small ? Short.toUnsignedInt(MemoryUtil.memGetShort(src + q * 12L)) : MemoryUtil.memGetInt(src + q * 24L);
			if ((first & 3) != 0 || first >>> 2 >= count) throw new IllegalArgumentException("Invalid sorted vertex " + first);
			MemoryUtil.memPutInt(dst + q * 4L, first >>> 2);
		}
	}

	public static ByteBuffer metalVertices(BufferBuilder.RenderedBuffer batch) {
		var state = batch.drawState();
		if (state.format() != DefaultVertexFormat.BLOCK || state.mode() != VertexFormat.Mode.QUADS ||
			state.indexOnly() || state.vertexCount() % 4 != 0 || state.format().getVertexSize() != STRIDE)
			throw new IllegalArgumentException("Expected 1.20.1 BLOCK quads");
		ByteBuffer target = SCRATCH.get();
		int size = Math.multiplyExact(state.vertexCount(), METAL_STRIDE);
		if (target == null || target.capacity() < size) {
			target = BufferUtils.createByteBuffer(size);
			SCRATCH.set(target);
		}
		target.clear().limit(size);
		long src = MemoryUtil.memAddress(batch.vertexBuffer()), dst = MemoryUtil.memAddress(target);
		for (int i = 0; i < state.vertexCount(); i++, src += STRIDE, dst += METAL_STRIDE)
			MemoryUtil.memCopy(src, dst, METAL_STRIDE);
		return target;
	}
}
