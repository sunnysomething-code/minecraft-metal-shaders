// SPDX-License-Identifier: Apache-2.0
package net.minecraft.server;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import mcopt.metal.compat.maps.MapShutdown;

/**
 * Standalone test double. Compile only with MapShutdown.java, without the game classpath.
 * Model the tile reader holding the world lock while waiting for a client shape.
 */
public final class MinecraftServer {
    private Thread server;
    private Boolean waitRequested;
    private final CountDownLatch stopping = new CountDownLatch(1);

    public Thread getRunningThread() { return server; }

    public void halt(boolean wait) {
        if (waitRequested != null) throw new AssertionError("duplicate halt");
        waitRequested = wait;
        stopping.countDown();
        if (wait && server != null) throw new AssertionError("would block the shape supplier");
    }

    public static void main(String[] args) throws Exception {
        MinecraftServer async = new MinecraftServer();
        MapShutdown.halt(async, false, () -> { throw new AssertionError("asynchronous halt"); });
        MinecraftServer vanilla = new MinecraftServer();
        MapShutdown.halt(vanilla, true, null);
        if (async.waitRequested || !vanilla.waitRequested) throw new AssertionError("wrong halt flag");

        for (boolean interrupt : new boolean[]{false, true}) {
            MinecraftServer game = new MinecraftServer();
            Object world = new Object();
            CountDownLatch locked = new CountDownLatch(1);
            CountDownLatch shape = new CountDownLatch(1);
            AtomicReference<Throwable> error = new AtomicReference<>();
            Thread reader = new Thread(() -> {
                synchronized (world) {
                    locked.countDown();
                    try {
                        if (!shape.await(3, TimeUnit.SECONDS)) throw new AssertionError("shape starved");
                    } catch (Throwable t) { error.set(t); }
                }
            });
            reader.start();
            if (!locked.await(3, TimeUnit.SECONDS)) throw new AssertionError("reader did not start");
            game.server = new Thread(() -> {
                try {
                    if (!game.stopping.await(3, TimeUnit.SECONDS)) throw new AssertionError("no stop");
                    synchronized (world) { /* unload world data */ }
                } catch (Throwable t) { error.set(t); }
            });
            game.server.start();
            Thread client = Thread.currentThread();
            if (interrupt) client.interrupt();
            MapShutdown.halt(game, true, () -> {
                if (Thread.currentThread() != client || game.stopping.getCount() != 0)
                    throw new AssertionError("unexpected supplier thread or order");
                shape.countDown();
            });
            if (Thread.interrupted() != interrupt || game.server.isAlive() || game.waitRequested)
                throw new AssertionError("halt did not preserve the wait contract");
            reader.join(3000);
            if (error.get() != null || reader.isAlive()) throw new AssertionError(error.get());
        }
        System.out.println("Xaero shutdown checks passed");
    }
}
