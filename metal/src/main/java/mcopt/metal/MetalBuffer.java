package mcopt.metal;

import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.ArrayDeque;
import org.lwjgl.system.MemoryUtil;

/**
 * A shared-storage MTLBuffer. On Apple silicon the CPU mapping *is* the GPU memory, so map() is a pointer
 * offset and uploads never need a staging copy. Mapping is unsynchronized, exactly like the Vulkan backend.
 */
public class MetalBuffer implements AutoCloseable {
	public static final int USAGE_MAP_READ = 1, USAGE_MAP_WRITE = 2, USAGE_COPY_SRC = 4, USAGE_COPY_DST = 8,
		USAGE_VERTEX = 16, USAGE_INDEX = 32, USAGE_UNIFORM = 64;
	private final long size;
	private final int usage;
	private int openMappings;
	/** The memory, which rename() can swap. */
	long handle, address;
	/** Submit index of the last command that touched this buffer on the GPU; see MetalEncoder.idle. */
	long lastUse = -1;
	/** One of Sodium's arena buffers (its terrain geometry), with MetalTerrain on: GPU copies into it go to the pre command buffer. */
	boolean arena;
	private final MetalResourceOwner encoder;
	private boolean closed, mapped;
	/** Memory rename() moved off and the GPU is done with, for the next rename. */
	private final ArrayDeque<Long> spares = new ArrayDeque<>();

	/**
	 * New MTLBuffer memory for a buffer of {@code size} bytes, rounded up to 16. Uniform blocks are often allocated at their
	 * packed size (a lone vec3: 12 bytes; Distant Horizons' and vanilla's blocks ending in a scalar), while the MSL struct
	 * the shader declares is padded to 16; Metal's API validation then reports the bound buffer as too short for the
	 * argument, although the padding is never read. The buffer keeps reporting the size it was asked for.
	 */
	static long allocate(long ctx, long size) {
		if (size < 0) throw new IllegalArgumentException("Negative Metal buffer size");
		long handle = Native.bufferNew(ctx, Math.max(16, Math.addExact(size, 15) & ~15L));
		if (handle == 0) throw new OutOfMemoryError("Cannot allocate Metal buffer of " + size + " bytes");
		return handle;
	}

	MetalBuffer(MetalResourceOwner encoder, long handle, int usage, long size) {
		this(encoder, handle, usage, size, Native.bufferContents(handle));
	}

	MetalBuffer(MetalResourceOwner encoder, long handle, int usage, long size, long address) {
		if (handle == 0) throw new OutOfMemoryError("Missing Metal buffer");
		if (size < 0) throw new IllegalArgumentException("Negative Metal buffer size");
		this.usage = usage;
		this.size = size;
		this.encoder = encoder;
		this.handle = handle;
		this.address = address;
	}

	public static MetalBuffer create(MetalResourceOwner owner, int usage, long size) {
		return new MetalBuffer(owner, allocate(owner.context(), size), usage, size);
	}

	/** Upload to new shared storage before any command can see it. The caller keeps its buffer position. */
	public static MetalBuffer upload(MetalResourceOwner owner, int usage, ByteBuffer data) {
		MetalBuffer buffer = create(owner, usage, data.remaining());
		try {
			MemoryUtil.memByteBuffer(buffer.address, data.remaining()).put(data.duplicate());
			return buffer;
		} catch (RuntimeException | Error failure) {
			buffer.close();
			throw failure;
		}
	}

	public int usage() { return usage; }
	public long size() { return size; }
	public long handle() {
		if (isClosed()) throw new IllegalStateException("Metal buffer is closed");
		return handle;
	}

	public MetalBufferSlice slice() { return slice(0, size); }
	public MetalBufferSlice slice(long offset, long length) { return new MetalBufferSlice(this, offset, length); }
	public MetalBufferSlice.MappedView map(boolean read, boolean write) { return map(0, size, read, write); }

	public boolean isClosed() {
		return this.closed;
	}

	@Override
	public void close() {
		if (!this.closed) {
			this.closed = true;
			if (openMappings == 0) this.encoder.releaseLater(this.handle);
			for (long spare : this.spares) this.encoder.releaseLater(spare);
			this.spares.clear();
		}
	}

	/**
	 * Moves this buffer onto other memory, for a write replacing all of it while the GPU may still read the old contents:
	 * commands encoded before keep reading those, and the old memory is reused once this submit is done with it. False for
	 * a buffer someone mapped, whose view would keep pointing at the old memory.
	 */
	boolean rename() {
		if (isClosed() || this.mapped || this.arena) return false;
		long old = this.handle;
		Long spare = this.spares.poll();
		this.handle = spare != null ? spare : allocate(this.encoder.context(), this.size());
		this.address = Native.bufferContents(this.handle);
		this.lastUse = -1;
		this.encoder.afterGpuFinishes(() -> {
			if (this.closed) Native.release(old);
			else this.spares.add(old);
		});
		return true;
	}

	public MetalBufferSlice.MappedView map(long offset, long length, boolean read, boolean write) {
		if (isClosed()) throw new IllegalStateException("Buffer already closed");
		if (address == 0) throw new IllegalStateException("Private Metal buffers cannot be mapped");
		if (!read && !write) throw new IllegalArgumentException("Mapping needs a read or write access mode");
		Objects.checkFromIndexSize(offset, length, size);
		ByteBuffer bytes = MemoryUtil.memByteBuffer(address + offset, Math.toIntExact(length));
		if (!write) bytes = bytes.asReadOnlyBuffer().order(bytes.order());
		var view = new MetalBufferSlice.MappedView(slice(offset, length), bytes, this::unmap);
		mapped = true;
		openMappings++;
		return view;
	}

	private void unmap() {
		if (--openMappings == 0 && closed) encoder.releaseLater(handle);
	}
}
