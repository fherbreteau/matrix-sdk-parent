package io.github.fherbreteau.matrix_client.test.internal;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReference;

import io.github.fherbreteau.matrix_client.test.MatrixServer;
import io.github.fherbreteau.matrix_client.test.MatrixServerConfiguration;

/** Registry that shares test homeserver instances by immutable configuration. */
public final class MatrixServerRegistry {
    private static final ConcurrentMap<MatrixServerConfiguration, ManagedServer> SERVERS = new ConcurrentHashMap<>();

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
     */
    public static MatrixServer acquire(MatrixServerConfiguration configuration) {
        return SERVERS.computeIfAbsent(configuration, key -> SERVER_FACTORY.get().create(key));
    }

    /**
     * Retrieves a previously acquired server for a configuration.
     *
     * @param configuration configuration identifying the server
     * @return the registered test server
     * @throws IllegalStateException if no server has been acquired for the configuration
     */
    public static MatrixServer get(MatrixServerConfiguration configuration) {
        ManagedServer server = SERVERS.get(configuration);
        if (server == null) {
            throw new IllegalStateException("Matrix server was not started for this configuration");
        }
        return server;
    }

    /**
     * Closes and removes every registered test server.
     *
     * @throws IllegalStateException if one or more servers fail to close; additional failures are suppressed
     */
    public static void closeAll() {
        RuntimeException closeFailure = null;
        for (ManagedServer server : SERVERS.values()) {
            try {
                server.close();
            } catch (RuntimeException e) {
                if (closeFailure == null) {
                    closeFailure = new IllegalStateException("Unable to close a Matrix test server", e);
                } else {
                    closeFailure.addSuppressed(e);
                }
            }
        }
        SERVERS.clear();
        if (closeFailure != null) {
            throw closeFailure;
        }
    }
}
