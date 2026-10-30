package io.github.fherbreteau.matrix_client.core.internal.model;

/**
 * Response body of the check of a registration token.
 *
 * @param valid whether the registration token is valid
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1registermloginregistration_tokenvalidity GET
 *       /_matrix/client/v1/register/m.login.registration_token/validity
 */
public record RegistrationTokenValidityResponse(boolean valid) {
}
