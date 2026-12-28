package io.github.fherbreteau.matrix_client.core.internal;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Fixed authentication with the {@code as_token}. The user of the sender is not part of the registration known to the
 * client, so it is read on first use and kept.
 */
final class ApplicationServiceAuthentication implements MatrixAuthentication {

    private final Map<String, String> headers;
    private final Supplier<UserId> userLookup;
    private final AtomicReference<UserId> userId = new AtomicReference<>();

    ApplicationServiceAuthentication(String asToken, Supplier<UserId> userLookup) {
        this.headers = Map.of("Authorization", "Bearer " + asToken);
        this.userLookup = userLookup;
    }

    @Override
    public boolean isAuthenticated() {
        return true;
    }

    @Override
    public Map<String, String> buildAuthenticationHeaders(boolean required) {
        return headers;
    }

    @Override
    public UserId userId() {
        UserId known = userId.get();
        if (known == null) {
            // Concurrent first uses may each look the user up; they all get the same answer.
            known = userLookup.get();
            userId.set(known);
        }
        return known;
    }
}
