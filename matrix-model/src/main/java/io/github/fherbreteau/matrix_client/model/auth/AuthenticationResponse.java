package io.github.fherbreteau.matrix_client.model.auth;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

/**
 * Body of the HTTP 401 response by which the homeserver asks for more authentication information on an endpoint that
 * uses the User-Interactive Authentication API. The client completes the stages of one of the {@code flows} by
 * repeating the request with an {@code auth} field (see {@link AuthenticationData}).
 * <p>
 * When a stage attempt failed but the client may try again, the response also carries the standard {@code errcode} and
 * {@code error} fields.
 *
 * @param completed the authentication types of the stages the client has already completed; {@code null} or empty
 *                      before the first completed stage
 * @param errcode   the error code of the failed stage attempt, for example {@code M_FORBIDDEN}; {@code null} if no
 *                      attempt failed
 * @param error     the human-readable message of the failed stage attempt; {@code null} if no attempt failed
 * @param flows     the authentication flows the server supports for this request; never {@code null}
 * @param params    the information the client needs to use some authentication types, keyed by authentication type, for
 *                      example the {@code m.login.terms} parameters (see {@link TermsParams}) or the {@code m.oauth}
 *                      parameters (see {@link OAuthParams}); {@code null} or empty if there are none
 * @param session   the session identifier to send back in the {@code auth} field of the following attempts of the same
 *                      request; {@code null} if the server did not give one
 * @spec https://spec.matrix.org/v1.19/client-server-api/#user-interactive-authentication-api User-Interactive
 *       Authentication API
 */
public record AuthenticationResponse(List<String> completed, String errcode, String error, List<FlowInformation> flows,
        Map<String, Map<String, Object>> params, String session) {

    /**
     * Creates a User-Interactive Authentication response.
     *
     * @param completed the completed stages
     * @param errcode   the error code of the failed stage attempt
     * @param error     the message of the failed stage attempt
     * @param flows     the supported authentication flows
     * @param params    the parameters of the authentication types
     * @param session   the session identifier
     * @throws NullPointerException if {@code flows} is {@code null}
     */
    public AuthenticationResponse {
        completed = ModelValues.immutableValue(completed);
        flows = ModelValues.immutableValue(flows);
        params = ModelValues.immutableValue(params);

        requireNonNull(flows);
    }

    /**
     * Authentication flow supported by the homeserver for the request: the client must complete all its stages, in
     * order.
     *
     * @param stages the authentication type of each stage of the flow, for example {@code m.login.password}; never
     *                   {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#user-interactive-authentication-api User-Interactive
     *       Authentication API
     */
    public record FlowInformation(List<String> stages) {

        /**
         * Creates an authentication flow.
         *
         * @param stages the authentication type of each stage
         * @throws NullPointerException if {@code stages} is {@code null}
         */
        public FlowInformation {
            stages = ModelValues.immutableValue(stages);

            requireNonNull(stages);
        }
    }
}
