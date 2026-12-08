package mcopt.metal;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Iterator;
import mcopt.metal.blaze.MetalSubmission;
import org.lwjgl.system.MemoryUtil;

/** Per-submission scratch storage in shared MTLBuffers. Pages become reusable after their GPU work retires. */
public final class MetalTransientMemory implements AutoCloseable {
	private static final long PAGE_BYTES = 1L << 20;

	private record Page(long handle, long address, long size) {}

	private final MetalSubmission frames;
	private final ArrayDeque<Page> available = new ArrayDeque<>();
	private Page current;
	private long recording, used;
	private boolean closed;

	public MetalTransientMemory(MetalSubmission frames) {
		this.frames = frames;
	}

	public MetalBufferSlice.MappedView allocateGpuMapped(long size, long alignment, int usage) {
		if (closed) throw new IllegalStateException("Metal transient memory is closed");
		if (size < 0 || alignment <= 0) throw new IllegalArgumentException("Invalid Metal transient allocation");
		int length = Math.toIntExact(size);
		frames.encoder(); // Reject new allocations if the submission has been closed.
		long submission = frames.recordingIndex();
		long offset = align(used, alignment);
		if (current == null || recording != submission || size > current.size() - offset) {
			Page page = acquire(Math.max(PAGE_BYTES, size));
			frames.afterGpuFinishes(() -> recycle(page));
			current = page;
			recording = submission;
			offset = 0;
		}
		used = offset + size;

		MetalBuffer buffer = new Transient(current, usage, submission);
		return new MetalBufferSlice.MappedView(buffer.slice(offset, size),
			MemoryUtil.memByteBuffer(current.address() + offset, length), () -> {});
	}

	public MetalBufferSlice uploadGpu(ByteBuffer data, long alignment, int usage) {
		try (var mapped = allocateGpuMapped(data.remaining(), alignment, usage)) {
			mapped.data().put(data.duplicate());
			return mapped.slice();
		}
	}

	private static long align(long offset, long alignment) {
		long remainder = offset % alignment;
		return remainder == 0 ? offset : Math.addExact(offset, alignment - remainder);
	}

	private Page acquire(long size) {
		for (Iterator<Page> iterator = available.iterator(); iterator.hasNext();) {
			Page page = iterator.next();
			if (page.size() >= size) {
				iterator.remove();
				return page;
			}
		}
		long handle = MetalBuffer.allocate(frames.context(), size);
		return new Page(handle, Native.bufferContents(handle), size);
	}

	private void recycle(Page page) {
		if (closed) Native.release(page.handle());
		else available.addFirst(page);
	}

	@Override
	public void close() {
		closed = true;
		current = null;
		for (Page page : available) Native.release(page.handle());
		available.clear();
	}

	/** A borrowed view of a page. The allocation expires on commit even when the page remains in flight. */
	private final class Transient extends MetalBuffer {
		private final long submission;

		Transient(Page page, int usage, long submission) {
			super(frames, page.handle(), usage, page.size(), page.address());
			this.submission = submission;
		}

		@Override
		public boolean isClosed() {
			return MetalTransientMemory.this.closed || submission != frames.recordingIndex();
		}

		@Override
		public void close() {}

		@Override
		boolean rename() {
			return false;
		}

		@Override
		public MetalBufferSlice.MappedView map(long offset, long length, boolean read, boolean write) {
			throw new IllegalStateException("Use the original mapping for transient storage");
		}
	}
}
