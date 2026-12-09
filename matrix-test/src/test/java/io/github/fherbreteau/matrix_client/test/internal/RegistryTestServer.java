package io.github.fherbreteau.matrix_client.test.internal;

import java.net.URI;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import io.github.fherbreteau.matrix_client.test.ApplicationServiceRegistration;

final class RegistryTestServer implements MatrixServerRegistry.ManagedServer {
    private final AtomicInteger closeCount;
    private final boolean failOnClose;

    RegistryTestServer(AtomicInteger closeCount, boolean failOnClose) {
        this.closeCount = closeCount;
        this.failOnClose = failOnClose;
    }

    @Override
    public URI baseUri() {
        return URI.create("http://localhost");
    }

    @Override
    public String image() {
        return "matrixdotorg/synapse:v1.164.1";
    }

    @Override
    public String username() {
        return "@test:localhost";
    }

    @Override
    public String password() {
        return "password";
    }

    @Override
    public boolean testUserAdmin() {
        return false;
    }

    @Override
    public boolean adminsOnlyInvitations() {
        return false;
    }

    @Override
    public List<ApplicationServiceRegistration> applicationServices() {
        return List.of();
    }

    @Override
    public ApplicationServiceRegistration applicationService(String id) {
        throw new IllegalArgumentException(id);
    }

    @Override
    public void close() {
        closeCount.incrementAndGet();
        if (failOnClose) {
            throw new IllegalStateException("synthetic close failure");
        }
    }
}
