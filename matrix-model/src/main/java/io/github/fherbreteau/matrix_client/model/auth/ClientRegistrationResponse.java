package io.github.fherbreteau.matrix_client.model.auth;

import java.net.URI;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;

/**
 * Registered OAuth 2.0 client: its identifier and the metadata the authorization server kept.
 *
 * @param clientId                the identifier of the client, to use in the authorization requests
 * @param applicationType         the kind of application, {@code web} when absent
 * @param clientName              the human-readable name of the client
 * @param clientUri               the {@code https} home page of the client; required by the specification
 * @param grantTypes              the grant types the client uses; must contain {@code authorization_code} and
 *                                    {@code refresh_token}
 * @param logoUri                 the logo of the client
 * @param policyUri               the privacy policy of the client
 * @param redirectUris            the redirect URIs of the authorization code grant
 * @param responseTypes           the response types the client uses; must contain {@code code}
 * @param tokenEndpointAuthMethod how the client authenticates at the token endpoint, such as {@code none}
 * @param tosUri                  the terms of service of the client
 * @param otherProperties         the other metadata, such as localized values like {@code client_name#fr}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#client-registration Client registration
 * @matrix.added v1.15
 */
public record ClientRegistrationResponse(String clientId, OAuthApplicationType applicationType, String clientName,
        URI clientUri, List<String> grantTypes, URI logoUri, URI policyUri, List<URI> redirectUris,
        List<String> responseTypes, String tokenEndpointAuthMethod, URI tosUri, Map<String, Object> otherProperties) {

    /** Creates a ClientRegistrationResponse value. */
    public ClientRegistrationResponse {
        grantTypes = ModelValues.immutableValue(grantTypes);
        redirectUris = ModelValues.immutableValue(redirectUris);
        responseTypes = ModelValues.immutableValue(responseTypes);
        otherProperties = ModelValues.immutableValue(otherProperties);
    }

}
