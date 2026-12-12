package mcopt.metal.own;

import java.util.concurrent.locks.ReentrantReadWriteLock;

/** A worker may finish a rebuild after its dispatcher was disposed and its arena recycled. */
public interface TerrainDispatcher {
	final class Lifetime {
		private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
		private boolean closed;

		public boolean enter() {
			lock.readLock().lock();
			if (!closed) return true;
			leave();
			return false;
		}

		public void leave() { lock.readLock().unlock(); }

		public void close(Runnable dispose) {
			lock.writeLock().lock();
			try {
				if (closed) return;
				closed = true;
				dispose.run();
			} finally {
				lock.writeLock().unlock();
			}
		}
	}

	Lifetime mcopt$lifetime();
}
