// SPDX-License-Identifier: Apache-2.0
package mcopt.metal;

import java.nio.ByteBuffer;
import java.util.Objects;

/** Byte range within a shared or private MTLBuffer. Sub-slices are relative to their parent. */
public record MetalBufferSlice(MetalBuffer buffer, long offset, long length) {
	public MetalBufferSlice {
		Objects.checkFromIndexSize(offset, length, buffer.size());
	}

	public MetalBufferSlice slice(long start, long size) {
		Objects.checkFromIndexSize(start, size, length);
		return new MetalBufferSlice(buffer, offset + start, size);
	}

	public MappedView map(boolean read, boolean write) {
		return buffer.map(offset, length, read, write);
	}

	public static final class MappedView implements AutoCloseable {
		private final MetalBufferSlice slice;
		private final ByteBuffer data;
		private Runnable release;

		MappedView(MetalBufferSlice slice, ByteBuffer data, Runnable release) {
			this.slice = slice;
			this.data = data;
			this.release = release;
		}

		public MetalBufferSlice slice() { return slice; }
		public ByteBuffer data() {
			if (release == null || slice.buffer().isClosed()) throw new IllegalStateException("Metal mapping has expired");
			return data;
		}

		@Override
		public void close() {
			if (release != null) {
				var action = release;
				release = null;
				action.run();
			}
		}
	}
}
