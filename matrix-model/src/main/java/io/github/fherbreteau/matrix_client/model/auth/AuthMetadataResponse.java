package io.github.fherbreteau.matrix_client.model.auth;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.net.URI;
import java.util.List;

/**
 * Metadata of the OAuth 2.0 authorization server used by the homeserver, as defined by RFC 8414 and the Matrix
 * extensions. The homeserver answers {@code 404 M_UNRECOGNIZED} when it does not support the OAuth 2.0 API.
 *
 * @param accountManagementActionsSupported the account management actions supported at {@code accountManagementUri},
 *                                              such as {@code org.matrix.profile} or {@code org.matrix.devices_list}.
 *                                              Added in Matrix v1.18.
 * @param accountManagementUri              the web page where the user manages their account. Added in Matrix v1.18.
 * @param authorizationEndpoint             the authorization endpoint, which the user opens in a browser
 * @param codeChallengeMethodsSupported     the supported PKCE code challenge methods; contains at least {@code S256}
 * @param deviceAuthorizationEndpoint       the device authorization endpoint (RFC 8628), for devices without a browser.
 *                                              Added in Matrix v1.18.
 * @param grantTypesSupported               the supported grant types; contains at least {@code authorization_code} and
 *                                              {@code refresh_token}. Changed in Matrix v1.18: may also contain the
 *                                              device code grant type.
 * @param issuer                            the identifier of the authorization server
 * @param promptValuesSupported             the supported values of the {@code prompt} parameter, such as {@code create}
 * @param registrationEndpoint              the dynamic client registration endpoint (RFC 7591)
 * @param responseModesSupported            the supported response modes; contains at least {@code query} and
 *                                              {@code fragment}
 * @param responseTypesSupported            the supported response types; contains at least {@code code}
 * @param revocationEndpoint                the token revocation endpoint (RFC 7009)
 * @param tokenEndpoint                     the token endpoint
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1auth_metadata GET
 *       /_matrix/client/v1/auth_metadata
 * @spec https://spec.matrix.org/v1.19/client-server-api/#server-metadata-discovery Server metadata discovery
 * @matrix.changed v1.18 Added {@code accountManagementActionsSupported}, {@code accountManagementUri} and
 *                 {@code deviceAuthorizationEndpoint}; the device code grant type may also be listed.
 * @matrix.added v1.15
 */
public record AuthMetadataResponse(List<String> accountManagementActionsSupported, URI accountManagementUri,
        URI authorizationEndpoint, List<String> codeChallengeMethodsSupported, URI deviceAuthorizationEndpoint,
        List<String> grantTypesSupported, URI issuer, List<String> promptValuesSupported, URI registrationEndpoint,
        List<String> responseModesSupported, List<String> responseTypesSupported, URI revocationEndpoint,
        URI tokenEndpoint) {
    /** Creates a AuthMetadataResponse value. */
    public AuthMetadataResponse {
        accountManagementActionsSupported = ModelValues.immutableValue(accountManagementActionsSupported);
        codeChallengeMethodsSupported = ModelValues.immutableValue(codeChallengeMethodsSupported);
        grantTypesSupported = ModelValues.immutableValue(grantTypesSupported);
        promptValuesSupported = ModelValues.immutableValue(promptValuesSupported);
        responseModesSupported = ModelValues.immutableValue(responseModesSupported);
        responseTypesSupported = ModelValues.immutableValue(responseTypesSupported);
    }

}
