package mcopt.metal.own;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;

/** Receives vanilla and Indigo writes through their real BufferBuilder entry points.
 * An owned layer recycles the same four vertices. Verify mode also retains the vanilla batch. */
public class TerrainQuadBuilder extends BufferBuilder {
	@FunctionalInterface
	public interface Output { void quad(ByteBuffer bytes, int offset); }

	private final Output output;
	private final boolean retain;
	private int count;

	public TerrainQuadBuilder(Output output, boolean retain) {
		super(32); // BufferBuilder allocates six times this size, including room for ensureVertexCapacity.
		this.output = output;
		this.retain = retain;
	}

	@Override
	public void begin(VertexFormat.Mode mode, VertexFormat format) {
		if (mode != VertexFormat.Mode.QUADS || format != DefaultVertexFormat.BLOCK || format.getVertexSize() != TerrainVertexLayout.STRIDE)
			throw new IllegalArgumentException("Expected BLOCK quads");
		count = 0;
		super.begin(mode, format);
	}

	@Override
	public void endVertex() {
		super.endVertex();
		if (++count != 4) return;
		count = 0;
		output.quad(buffer, nextElementByte - 4 * TerrainVertexLayout.STRIDE);
		if (!retain) {
			nextElementByte = 0;
			vertices = 0;
		}
	}

	@Override
	public RenderedBuffer endOrDiscardIfEmpty() {
		if (count != 0) throw new IllegalStateException("Incomplete terrain quad");
		return super.endOrDiscardIfEmpty();
	}
}
