package io.github.fherbreteau.matrix_client.core.internal.model;

import io.github.fherbreteau.matrix_client.model.room.membership.Invite3pid;

public record Invite3pidRequest(String address, String idAccessToken, String idServer, String medium) {

    public Invite3pidRequest(Invite3pid invite3pid) {
        this(invite3pid.address(), invite3pid.idAccessToken(), invite3pid.idServer(), invite3pid.medium());
    }
}
