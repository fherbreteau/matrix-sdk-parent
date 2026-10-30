package io.github.fherbreteau.matrix_client.model.auth;

import java.net.URI;

/**
 * Parameters of the {@code m.oauth} authentication type, found under the {@code m.oauth} key of the {@code params} of a
 * User-Interactive Authentication response. The client opens the URL so that the user approves the action in the
 * account management web interface of the homeserver, then repeats the request with only the {@code session} in its
 * {@code auth} field.
 *
 * @param url the page of the OAuth account management web interface where the user approves the action, with the
 *                {@code https} (recommended) or {@code http} scheme
 * @spec https://spec.matrix.org/v1.19/client-server-api/#definition-moauth-params m.oauth params
 * @matrix.added v1.17
 */
public record OAuthParams(URI url) {
}
