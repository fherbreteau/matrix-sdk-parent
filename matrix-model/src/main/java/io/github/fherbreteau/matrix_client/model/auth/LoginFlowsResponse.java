package io.github.fherbreteau.matrix_client.model.auth;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.List;

/**
 * Login types supported by the homeserver through the legacy login API.
 *
 * @param flows the supported login types
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3login GET /_matrix/client/v3/login
 */
public record LoginFlowsResponse(List<LoginFlow> flows) {
    /** Creates a LoginFlowsResponse value. */
    public LoginFlowsResponse {
        flows = ModelValues.immutableValue(flows);
    }

    /**
     * Login type supported by the homeserver. The fields specific to one login type are {@code null} for the others.
     *
     * @param getLoginToken       for the {@code m.login.token} type only, whether the server supports generating login
     *                                tokens with {@code POST /login/get_token}, so that the client can offer to sign in
     *                                from another logged-in device
     * @param identityProviders   for the {@code m.login.sso} type only, the identity providers to present to the user,
     *                                typically as one button each; {@code null} or empty if the server does not list
     *                                them
     * @param oauthAwarePreferred for the {@code m.login.sso} type only, whether this flow is preferred over the other
     *                                login types; when {@code true}, OAuth 2.0 aware clients must only offer this flow.
     *                                Added in Matrix v1.18.
     * @param type                the login type, to send as the {@code type} of the login request, for example
     *                                {@code m.login.password}; never {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3login_response-200_loginflow LoginFlow
     * @spec https://spec.matrix.org/v1.19/client-server-api/#definition-mloginsso-flow-schema m.login.sso flow schema
     * @matrix.changed v1.18 Added {@code oauthAwarePreferred}.
     */
    public record LoginFlow(Boolean getLoginToken, List<IdentityProvider> identityProviders,
            Boolean oauthAwarePreferred, String type) {

        /**
         * Creates a login type.
         *
         * @param getLoginToken       whether the server supports generating login tokens, or {@code null}
         * @param identityProviders   the identity providers of an {@code m.login.sso} flow, or {@code null}
         * @param oauthAwarePreferred whether an {@code m.login.sso} flow is preferred, or {@code null}
         * @param type                the login type
         * @throws NullPointerException if {@code type} is {@code null}
         */
        public LoginFlow {
            identityProviders = ModelValues.immutableValue(identityProviders);

            requireNonNull(type);
        }
    }

    /**
     * Identity provider (IdP) the user can sign in with. Its {@code id} selects it in
     * {@code GET /login/sso/redirect/{idpId}}.
     *
     * @param brand the kind of common SSO provider, for example {@code github}, from the registry maintained by the
     *                  Matrix project or unregistered; clients should prefer it over the {@code icon}. {@code null} if
     *                  not given.
     * @param icon  the {@code mxc://} URI of an image representing the identity provider; {@code null} if not given
     * @param id    the opaque identifier of the identity provider, unique on the homeserver; never {@code null}
     * @param name  the human-readable name of the identity provider, to show to the user; never {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#client-login-via-sso Client login via SSO
     */
    public record IdentityProvider(String brand, URI icon, String id, String name) {

        /**
         * Creates an identity provider.
         *
         * @param brand the kind of common SSO provider, or {@code null}
         * @param icon  the {@code mxc://} URI of the icon, or {@code null}
         * @param id    the identifier of the identity provider
         * @param name  the human-readable name
         * @throws NullPointerException if {@code id} or {@code name} is {@code null}
         */
        public IdentityProvider {
            requireNonNull(id);
            requireNonNull(name);
        }
    }
}
