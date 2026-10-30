package io.github.fherbreteau.matrix_client.core.internal.model;

import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;

/**
 * Body whose only field is the additional authentication data of the User-Interactive Authentication API.
 *
 * @param auth the authentication data; {@code null} for the first attempt
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv1loginget_token POST
 *       /_matrix/client/v1/login/get_token
 * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3devicesdeviceid DELETE
 *       /_matrix/client/v3/devices/{deviceId}
 */
public record AuthBody(AuthenticationData auth) {
}
