package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;

import io.github.fherbreteau.matrix_client.core.auth.SsoAction;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

/**
 * Builds the single sign-on redirect address.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#sso-client-login SSO client login
 */
public final class SsoRedirect {

    private SsoRedirect() {
    }

    /** Returns the homeserver found by discovery. */
    public static URI discover(URI baseUri, JsonCodec codec, Transport transport) {
        return MatrixContext.resolveBaseUri(true, baseUri, codec, transport);
    }

    public static URI address(URI homeserver, URI redirectUrl, String identityProvider, SsoAction action) {
        UriBuilder builder = UriBuilder.fromBase(homeserver);
        if (identityProvider == null) {
            builder.path("/_matrix/client/v3/login/sso/redirect");
        } else {
            builder.path("/_matrix/client/v3/login/sso/redirect/{idpId}", identityProvider);
        }
        return builder.queryParam("redirectUrl", redirectUrl).queryParam("action", action.wireValue()).build();
    }
}
