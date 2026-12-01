package io.github.fherbreteau.matrix_client.model.account;

import static java.util.Objects.requireNonNull;

import java.net.URI;

/**
 * Validation session started by a request for an email or phone number validation token.
 *
 * @param sid       the session ID, made of the characters {@code [0-9a-zA-Z.=_-]}, not empty and at most 255 characters
 *                      long; never {@code null}
 * @param submitUrl the URL where the client must submit the validation token entered by the user, with the same
 *                      request, response and error codes as the {@code submitToken} endpoints of the Identity Service
 *                      API; {@code null} if the validation happens without the client. Changed in Matrix v1.18: the
 *                      error codes of the URL are also those of the Identity Service API endpoints.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3registeremailrequesttoken POST
 *       /_matrix/client/v3/register/email/requestToken
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3registermsisdnrequesttoken POST
 *       /_matrix/client/v3/register/msisdn/requestToken
 * @matrix.changed v1.18 The error codes of {@code submitUrl} are also those of the Identity Service API endpoints.
 */
public record RequestTokenResponse(String sid, URI submitUrl) {

    /**
     * Creates a validation token response.
     *
     * @param sid       the session ID
     * @param submitUrl the URL where to submit the validation token
     * @throws NullPointerException if {@code sid} is {@code null}
     */
    public RequestTokenResponse {
        requireNonNull(sid);
    }
}
