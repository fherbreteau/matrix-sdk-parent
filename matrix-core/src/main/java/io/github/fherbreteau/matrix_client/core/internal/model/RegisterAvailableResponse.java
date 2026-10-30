package io.github.fherbreteau.matrix_client.core.internal.model;

/**
 * Response body of the check of a username before registration.
 *
 * @param available whether the username is available
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3registeravailable GET
 *       /_matrix/client/v3/register/available
 */
public record RegisterAvailableResponse(boolean available) {
}
