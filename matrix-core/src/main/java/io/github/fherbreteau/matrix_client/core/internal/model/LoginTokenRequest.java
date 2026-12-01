package io.github.fherbreteau.matrix_client.core.internal.model;

import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;

public record LoginTokenRequest(AuthenticationData auth) {

}
