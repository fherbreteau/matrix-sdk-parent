package io.github.fherbreteau.matrix_client.test.internal;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import io.github.fherbreteau.matrix_client.test.MatrixServer;
import io.github.fherbreteau.matrix_client.test.MatrixServerConfiguration;

/** Registry that shares test homeserver instances by immutable configuration. */
public final class MatrixServerRegistry {
    private static final ConcurrentMap<MatrixServerConfiguration, CompletableFuture<ManagedServer>> SERVERS = new ConcurrentHashMap<>();
    private static final String SHUTTING_DOWN_MESSAGE = "Matrix server registry is shutting down";

    // Guards closing and acquisitionsInProgress; never held while a server is created or closed.
    private static final Lock LIFECYCLE_LOCK = new ReentrantLock();
    private static final Condition LIFECYCLE_CHANGED = LIFECYCLE_LOCK.newCondition();
    private static boolean closing;
    private static int acquisitionsInProgress;

    private static final AtomicReference<ServerFactory> SERVER_FACTORY = new AtomicReference<>(SynapseContainer::new);

    interface ManagedServer extends MatrixServer, AutoCloseable {
        @Override
        void close();
    }

    @FunctionalInterface
    interface ServerFactory {
        ManagedServer create(MatrixServerConfiguration configuration);
    }

    static synchronized void setServerFactoryForTesting(ServerFactory factory) {
        SERVER_FACTORY.set(factory);
    }

    static synchronized void resetServerFactoryForTesting() {
        SERVER_FACTORY.set(SynapseContainer::new);
    }

    private MatrixServerRegistry() {
    }

    /**
     * Acquires the server for a configuration, creating it once when absent.
     *
     * @param configuration configuration identifying the shared server
     * @return the shared test server
     * @throws IllegalStateException if the registry is shutting down, or starts shutting down before the acquisition
     *                                   completes; in the latter case the server is closed by that shutdown
     */
    public static MatrixServer acquire(MatrixServerConfiguration configuration) {
        beginAcquisition();
        MatrixServer server;
        boolean shutdownStarted;
        try {
            server = getOrCreate(configuration);
        } finally {
            shutdownStarted = endAcquisition();
        }
        if (shutdownStarted) {
            throw new IllegalStateException(SHUTTING_DOWN_MESSAGE);
        }
        return server;
    }

    /**
     * Retrieves a previously acquired server for a configuration.
     *
     * @param configuration configuration identifying the server
     * @return the registered test server
     * @throws IllegalStateException if no server has been acquired for the configuration
     */
    public static MatrixServer get(MatrixServerConfiguration configuration) {
        CompletableFuture<ManagedServer> server = SERVERS.get(configuration);
        if (server == null || server.state() != Future.State.SUCCESS) {
            throw new IllegalStateException("Matrix server was not started for this configuration");
        }
        return server.resultNow();
    }

    /**
     * Closes and removes every registered test server, then reopens the registry.
     * <p>
     * Acquisitions already in progress are awaited so that their servers are closed too; acquisitions requested during
     * the shutdown are rejected.
     *
     * @throws IllegalStateException if one or more servers fail to close; additional failures are suppressed
     */
    public static void closeAll() {
        beginShutdown();
        try {
            closeRegisteredServers();
        } finally {
            endShutdown();
        }
    }

    @SuppressWarnings("java:S1181")
    private static ManagedServer getOrCreate(MatrixServerConfiguration configuration) {
        CompletableFuture<ManagedServer> pending = new CompletableFuture<>();
        CompletableFuture<ManagedServer> existing = SERVERS.putIfAbsent(configuration, pending);
        if (existing != null) {
            return await(existing);
        }
        try {
            ManagedServer server = SERVER_FACTORY.get().create(configuration);
            pending.complete(server);
            return server;
        } catch (RuntimeException | Error e) {
            SERVERS.remove(configuration, pending);
            pending.completeExceptionally(e);
            throw e;
        }
    }

    private static ManagedServer await(CompletableFuture<ManagedServer> server) {
        try {
            return server.join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            if (e.getCause() instanceof Error cause) {
                throw cause;
            }
            throw e;
        }
    }

    private static void beginAcquisition() {
        LIFECYCLE_LOCK.lock();
        try {
            if (closing) {
                throw new IllegalStateException(SHUTTING_DOWN_MESSAGE);
            }
            acquisitionsInProgress++;
        } finally {
            LIFECYCLE_LOCK.unlock();
        }
    }

    private static boolean endAcquisition() {
        LIFECYCLE_LOCK.lock();
        try {
            acquisitionsInProgress--;
            LIFECYCLE_CHANGED.signalAll();
            return closing;
        } finally {
            LIFECYCLE_LOCK.unlock();
        }
    }

    private static void beginShutdown() {
        LIFECYCLE_LOCK.lock();
        try {
            while (closing) {
                LIFECYCLE_CHANGED.awaitUninterruptibly();
            }
            closing = true;
            while (acquisitionsInProgress > 0) {
                LIFECYCLE_CHANGED.awaitUninterruptibly();
            }
        } finally {
            LIFECYCLE_LOCK.unlock();
        }
    }

    private static void endShutdown() {
        LIFECYCLE_LOCK.lock();
        try {
            closing = false;
            LIFECYCLE_CHANGED.signalAll();
        } finally {
            LIFECYCLE_LOCK.unlock();
        }
    }

    // Only called during shutdown: no acquisition is running, so every registered future is successful.
    @SuppressWarnings("java:S1181")
    private static void closeRegisteredServers() {
        RuntimeException closeFailure = null;
        try {
            for (CompletableFuture<ManagedServer> server : SERVERS.values()) {
                try {
                    server.resultNow().close();
                } catch (RuntimeException | Error e) {
                    if (closeFailure == null) {
                        closeFailure = new IllegalStateException("Unable to close a Matrix test server", e);
                    } else {
                        closeFailure.addSuppressed(e);
                    }
                }
            }
        } finally {
            SERVERS.clear();
        }
        if (closeFailure != null) {
            throw closeFailure;
        }
    }
}
