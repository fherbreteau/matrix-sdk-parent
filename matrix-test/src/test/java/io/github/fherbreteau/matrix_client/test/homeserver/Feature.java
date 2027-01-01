package io.github.fherbreteau.matrix_client.test.homeserver;

import java.util.function.Predicate;

import io.github.fherbreteau.matrix_client.test.EnableMatrix;

/** A server feature which a test needs. */
public enum Feature {
    /** Users can register themselves. */
    REGISTRATION(EnableMatrix::userRegistration),
    /** Password logins can issue refresh tokens. */
    REFRESH_TOKENS(EnableMatrix::refreshTokens),
    /** The server stores media. */
    MEDIA_REPOSITORY(EnableMatrix::mediaRepository);

    private final Predicate<EnableMatrix> offered;

    Feature(Predicate<EnableMatrix> offered) {
        this.offered = offered;
    }

    boolean offeredBy(EnableMatrix configuration) {
        return offered.test(configuration);
    }
}
