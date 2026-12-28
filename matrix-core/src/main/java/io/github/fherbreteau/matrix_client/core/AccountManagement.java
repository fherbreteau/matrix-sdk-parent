package io.github.fherbreteau.matrix_client.core;

import java.util.List;

import io.github.fherbreteau.matrix_client.core.exception.AdditionalAuthenticationRequiredMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RateLimitMatrixException;
import io.github.fherbreteau.matrix_client.model.account.Add3pidRequest;
import io.github.fherbreteau.matrix_client.model.account.Bind3pidRequest;
import io.github.fherbreteau.matrix_client.model.account.Delete3pidRequest;
import io.github.fherbreteau.matrix_client.model.account.EmailValidationRequest;
import io.github.fherbreteau.matrix_client.model.account.IdServerUnbindResult;
import io.github.fherbreteau.matrix_client.model.account.MsisdnValidationRequest;
import io.github.fherbreteau.matrix_client.model.account.RequestTokenResponse;
import io.github.fherbreteau.matrix_client.model.account.ThirdPartyIdentifier;
import io.github.fherbreteau.matrix_client.model.account.Unbind3pidRequest;

/**
 * Manages the authenticated user's third-party identifiers and registration-token checks.
 *
 * <p>
 * Methods that access or change account identifiers require an authenticated access token. Registration-token validity
 * and validation-token requests do not require an authenticated user. Endpoint failures are reported as
 * {@link MatrixException} with the Matrix error code where present; rate-limited responses use
 * {@link RateLimitMatrixException}.
 */
public interface AccountManagement {

    /**
     * Checks whether a registration token is valid at the time of the request.
     *
     * @param token registration token to check
     * @return {@code true} if the homeserver currently considers the token valid
     * @throws NullPointerException if {@code token} is {@code null}
     * @throws MatrixException      if the homeserver rejects the request or rate-limits the check
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1registermloginregistration_tokenvalidity
     *       GET /_matrix/client/v1/register/m.login.registration_token/validity
     */
    boolean isRegistrationTokenValid(String token);

    /**
     * Lists the third-party identifiers associated with the authenticated account.
     *
     * @return the identifiers currently associated with the account
     * @throws MatrixException               if the homeserver rejects the authenticated request, including for rate
     *                                           limiting
     * @throws UnsupportedOperationException if the client belongs to an application service; no request is sent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3account3pid GET
     *       /_matrix/client/v3/account/3pid
     */
    List<ThirdPartyIdentifier> getThirdPartyIdentifiers();

    /**
     * Requests an email validation token for associating an email address with an account.
     *
     * @param request email address and identity-server details for the token request
     * @return the homeserver's token-request response
     * @throws NullPointerException          if {@code request} is {@code null}
     * @throws MatrixException               if the homeserver rejects the request, including for rate limiting
     * @throws UnsupportedOperationException if the client belongs to an application service; no request is sent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3account3pidemailrequesttoken POST
     *       /_matrix/client/v3/account/3pid/email/requestToken
     */
    RequestTokenResponse requestEmailValidationToken(EmailValidationRequest request);

    /**
     * Requests an SMS validation token for associating a phone number with an account.
     *
     * @param request phone number and identity-server details for the token request
     * @return the homeserver's token-request response
     * @throws NullPointerException          if {@code request} is {@code null}
     * @throws MatrixException               if the homeserver rejects the request, including for rate limiting
     * @throws UnsupportedOperationException if the client belongs to an application service; no request is sent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3account3pidmsisdnrequesttoken POST
     *       /_matrix/client/v3/account/3pid/msisdn/requestToken
     */
    RequestTokenResponse requestMsisdnValidationToken(MsisdnValidationRequest request);

    /**
     * Adds a validated third-party identifier to the authenticated account.
     *
     * @param request identifier and user-interactive authentication data
     * @throws NullPointerException                            if {@code request} is {@code null}
     * @throws AdditionalAuthenticationRequiredMatrixException if the homeserver requires another user-interactive
     *                                                             authentication stage
     * @throws MatrixException                                 if the homeserver rejects the request, including for rate
     *                                                             limiting
     * @throws UnsupportedOperationException                   if the client belongs to an application service; no
     *                                                             request is sent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3account3pidadd POST
     *       /_matrix/client/v3/account/3pid/add
     */
    void addThirdPartyIdentifier(Add3pidRequest request);

    /**
     * Binds a third-party identifier to the authenticated Matrix account through an identity server.
     *
     * @param request binding details and user-interactive authentication data
     * @throws NullPointerException                            if {@code request} is {@code null}
     * @throws AdditionalAuthenticationRequiredMatrixException if the homeserver requires another user-interactive
     *                                                             authentication stage
     * @throws MatrixException                                 if the homeserver rejects the request, including for rate
     *                                                             limiting
     * @throws UnsupportedOperationException                   if the client belongs to an application service; no
     *                                                             request is sent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3account3pidbind POST
     *       /_matrix/client/v3/account/3pid/bind
     */
    void bindThirdPartyIdentifier(Bind3pidRequest request);

    /**
     * Removes a third-party identifier and reports the identity-server unbind outcome.
     *
     * @param request identifier to remove and user-interactive authentication data
     * @return the identity-server unbind result returned by the homeserver
     * @throws NullPointerException                            if {@code request} is {@code null}
     * @throws AdditionalAuthenticationRequiredMatrixException if the homeserver requires another user-interactive
     *                                                             authentication stage
     * @throws MatrixException                                 if the homeserver rejects the request, including for rate
     *                                                             limiting
     * @throws UnsupportedOperationException                   if the client belongs to an application service; no
     *                                                             request is sent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3account3piddelete POST
     *       /_matrix/client/v3/account/3pid/delete
     */
    IdServerUnbindResult deleteThirdPartyIdentifier(Delete3pidRequest request);

    /**
     * Unbinds a third-party identifier from its identity server.
     *
     * @param request identifier and user-interactive authentication data
     * @return the identity-server unbind result returned by the homeserver
     * @throws NullPointerException                            if {@code request} is {@code null}
     * @throws AdditionalAuthenticationRequiredMatrixException if the homeserver requires another user-interactive
     *                                                             authentication stage
     * @throws MatrixException                                 if the homeserver rejects the request, including for rate
     *                                                             limiting
     * @throws UnsupportedOperationException                   if the client belongs to an application service; no
     *                                                             request is sent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3account3pidunbind POST
     *       /_matrix/client/v3/account/3pid/unbind
     */
    IdServerUnbindResult unbindThirdPartyIdentifier(Unbind3pidRequest request);
}
