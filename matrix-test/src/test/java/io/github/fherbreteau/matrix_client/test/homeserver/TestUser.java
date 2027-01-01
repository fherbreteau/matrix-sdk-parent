package io.github.fherbreteau.matrix_client.test.homeserver;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.model.UserId;

/** A user created for one test, with a client which logs in on its first authenticated request. */
public record TestUser(UserId userId, String password, MatrixClient client) {

    /** The localpart of the user ID. */
    public String localpart() {
        return userId.value().substring(1, userId.value().indexOf(':'));
    }
}
