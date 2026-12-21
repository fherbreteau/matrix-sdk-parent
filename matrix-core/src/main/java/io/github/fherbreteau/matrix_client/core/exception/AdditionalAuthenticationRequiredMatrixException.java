package io.github.fherbreteau.matrix_client.core.exception;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.auth.AuthenticationResponse;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationResponse.FlowInformation;

/**
 * Indicates that the homeserver requires another stage of user-interactive authentication.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#user-interactive-authentication-api User-Interactive
 *       Authentication API
 */
@SuppressWarnings({ "java:S110", "java:S1948" })
public class AdditionalAuthenticationRequiredMatrixException extends UnauthorizedMatrixException {

    /** Authentication stages the homeserver reports as already complete. */
    private final List<String> completed;

    /** Authentication flows the homeserver offers for the request. */
    private final List<FlowInformation> flows;

    /** Additional parameters supplied by the homeserver for authentication methods. */
    private final Map<String, Map<String, Object>> params;

    /** Session identifier used to continue the interactive authentication flow. */
    private final String session;

    /**
     * Creates an exception carrying the authentication information from the homeserver response.
     *
     * @param response the response describing completed stages, available flows, parameters, and session
     * @throws NullPointerException if {@code response} is {@code null}
     */
    public AdditionalAuthenticationRequiredMatrixException(AuthenticationResponse response) {
        super(response.errcode(), response.error());
        this.completed = response.completed();
        this.flows = response.flows();
        this.params = response.params();
        this.session = response.session();
    }

    /**
     * Returns the authentication stages already completed for this request.
     *
     * @return the completed stage identifiers, or {@code null} if the response omitted them
     */
    public List<String> completed() {
        return completed;
    }

    /**
     * Returns the authentication flows supported for this request.
     *
     * @return the supported flows; non-null for a constructed exception
     */
    public List<FlowInformation> flows() {
        return flows;
    }

    /**
     * Returns parameters required by authentication types in the supported flows.
     *
     * @return parameters keyed by authentication type, or {@code null} if the response omitted them
     */
    public Map<String, Map<String, Object>> params() {
        return params;
    }

    /**
     * Returns the session identifier to include in subsequent authentication attempts for this request.
     *
     * @return the session identifier, or {@code null} if the response omitted it
     */
    public String session() {
        return session;
    }
}
