package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.UserManagement;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.account.EmailAddress;
import io.github.fherbreteau.matrix_client.model.account.RegisterRequest;
import io.github.fherbreteau.matrix_client.model.account.RegisterResponse;
import io.github.fherbreteau.matrix_client.model.account.RequestTokenResponse;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.openid.OpenIdTokenResponse;
import java.net.URI;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link UserManagement}. Every operation returns without waiting for the network and gives the
 * result of the blocking form. The exceptions documented as thrown complete the returned future instead, and cancelling
 * a future cancels the request in flight.
 */
public interface AsyncUserManagement {

    /**
     * Registers a regular Matrix user.
     *
     * @param request registration parameters
     * @return a future completed with registration result, including credentials when login is not inhibited
     * @throws MatrixException      if registration fails, including when user-interactive authentication is required
     *                                  but cannot be completed
     * @throws NullPointerException if {@code request} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3register POST
     *       /_matrix/client/v3/register
     */
    default CompletableFuture<RegisterResponse> registerUser(RegisterRequest request) {
        return register("user", request);
    }

    /**
     * Registers a guest account.
     *
     * @param request registration parameters
     * @return a future completed with registration result
     * @throws MatrixException      if registration fails, including when user-interactive authentication is required
     *                                  but cannot be completed
     * @throws NullPointerException if {@code request} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3register POST
     *       /_matrix/client/v3/register
     */
    default CompletableFuture<RegisterResponse> registerGuest(RegisterRequest request) {
        return register("guest", request);
    }

    /**
     * Registers an account of the specified kind.
     *
     * @param kind    account kind, typically {@code user} or {@code guest}
     * @param request registration parameters
     * @return a future completed with registration result
     * @throws MatrixException      if registration fails, including when user-interactive authentication is required
     *                                  but cannot be completed
     * @throws NullPointerException if {@code request} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3register POST
     *       /_matrix/client/v3/register
     */
    CompletableFuture<RegisterResponse> register(String kind, RegisterRequest request);

    /**
     * Checks whether a username is available for registration.
     *
     * @param username username to check
     * @return a future completed with {@code true} if available; {@code false} otherwise
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code username} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3registeravailable GET
     *       /_matrix/client/v3/register/available
     */
    CompletableFuture<Boolean> checkAvailable(String username);

    /**
     * Requests an email validation token for account registration.
     *
     * @param clientSecret  client-generated secret used to identify the validation session
     * @param email         email address to validate
     * @param idAccessToken identity-server access token, or {@code null} when omitted
     * @param idServer      identity-server name, or {@code null} when omitted
     * @param nextLink      URI to visit after validation, or {@code null} when omitted
     * @param sendAttempt   number of the send attempt
     * @return a future completed with validation session details
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code clientSecret} or {@code email} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3registeremailrequesttoken POST
     *       /_matrix/client/v3/register/email/requestToken
     */
    CompletableFuture<RequestTokenResponse> requestTokenForEmail(String clientSecret, EmailAddress email,
            String idAccessToken, String idServer, URI nextLink, int sendAttempt);

    /**
     * Requests an SMS validation token for account registration.
     *
     * @param clientSecret  client-generated secret used to identify the validation session
     * @param country       ISO 3166-1 alpha-2 country code
     * @param phoneNumber   phone number to validate
     * @param idAccessToken identity-server access token, or {@code null} when omitted
     * @param idServer      identity-server name, or {@code null} when omitted
     * @param nextLink      URI to visit after validation, or {@code null} when omitted
     * @param sendAttempt   number of the send attempt
     * @return a future completed with validation session details
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code clientSecret}, {@code country} or {@code phoneNumber} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3registermsisdnrequesttoken POST
     *       /_matrix/client/v3/register/msisdn/requestToken
     */
    CompletableFuture<RequestTokenResponse> requestTokenForMsisdn(String clientSecret, String country,
            String phoneNumber, String idAccessToken, String idServer, URI nextLink, int sendAttempt);

    /**
     * Changes the authenticated account's password.
     *
     * @param auth          user-interactive authentication data, or {@code null} when not supplied
     * @param logoutDevices whether to log out other devices, or {@code null} to use the server default
     * @param newPassword   new account password
     * @return a future completed once the operation is done
     * @throws MatrixException               if the change fails or additional user-interactive authentication is
     *                                           required
     * @throws NullPointerException          if {@code newPassword} is {@code null}
     * @throws UnsupportedOperationException if the client belongs to an application service; no request is sent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3accountpassword POST
     *       /_matrix/client/v3/account/password
     */
    CompletableFuture<Void> changePassword(AuthenticationData auth, Boolean logoutDevices, String newPassword);

    /**
     * Requests an OpenID token for a Matrix user.
     *
     * @param userId user for whom to request a token
     * @return a future completed with the OpenID token and its validity information
     * @throws MatrixException      if the homeserver rejects the request or its response cannot be decoded
     * @throws NullPointerException if {@code userId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3useruseridopenidrequest_token POST
     *       /_matrix/client/v3/user/{userId}/openid/request_token
     */
    CompletableFuture<OpenIdTokenResponse> requestOpenIdToken(UserId userId);

    /**
     * Reports an issue with a Matrix user.
     *
     * @param userId user to report
     * @param reason explanation for the report
     * @return a future completed once the operation is done
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code userId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3usersuseridreport POST
     *       /_matrix/client/v3/users/{userId}/report
     * @matrix.added v1.14
     */
    CompletableFuture<Void> report(UserId userId, String reason);

    /**
     * Requests an email validation token for password reset.
     *
     * @param clientSecret  client-generated secret used to identify the validation session
     * @param email         email address to validate
     * @param idAccessToken identity-server access token, or {@code null} when omitted
     * @param idServer      identity-server name, or {@code null} when omitted
     * @param nextLink      URI to visit after validation, or {@code null} when omitted
     * @param sendAttempt   number of the send attempt
     * @return a future completed with validation session details
     * @throws MatrixException               if the request fails or its response cannot be decoded
     * @throws NullPointerException          if {@code clientSecret} or {@code email} is {@code null}
     * @throws UnsupportedOperationException if the client belongs to an application service; no request is sent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3accountpasswordemailrequesttoken POST
     *       /_matrix/client/v3/account/password/email/requestToken
     */
    CompletableFuture<RequestTokenResponse> resetPasswordForEmail(String clientSecret, EmailAddress email,
            String idAccessToken, String idServer, URI nextLink, int sendAttempt);

    /**
     * Requests an SMS validation token for password reset.
     *
     * @param clientSecret  client-generated secret used to identify the validation session
     * @param country       ISO 3166-1 alpha-2 country code
     * @param phoneNumber   phone number to validate
     * @param idAccessToken identity-server access token, or {@code null} when omitted
     * @param idServer      identity-server name, or {@code null} when omitted
     * @param nextLink      URI to visit after validation, or {@code null} when omitted
     * @param sendAttempt   number of the send attempt
     * @return a future completed with validation session details
     * @throws MatrixException               if the request fails or its response cannot be decoded
     * @throws NullPointerException          if {@code clientSecret}, {@code country} or {@code phoneNumber} is
     *                                           {@code null}
     * @throws UnsupportedOperationException if the client belongs to an application service; no request is sent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3accountpasswordmsisdnrequesttoken POST
     *       /_matrix/client/v3/account/password/msisdn/requestToken
     */
    CompletableFuture<RequestTokenResponse> resetPasswordForMsisdn(String clientSecret, String country,
            String phoneNumber, String idAccessToken, String idServer, URI nextLink, int sendAttempt);

    /**
     * Deactivates the authenticated account.
     *
     * @param erase    whether the homeserver should erase account data, or {@code null} to use the server default
     * @param idServer identity server to notify, or {@code null} if not supplied
     * @return a future completed with identity-server unbind result, or {@code null} when no identity-server unbind
     *         result is returned
     * @throws MatrixException if deactivation fails or additional user-interactive authentication is required
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3accountdeactivate POST
     *       /_matrix/client/v3/account/deactivate
     */
    default CompletableFuture<String> deactivateAccount(Boolean erase, String idServer) {
        return deactivateAccount(null, erase, idServer);
    }

    /**
     * Deactivates the authenticated account using the supplied user-interactive authentication data.
     *
     * @param auth     user-interactive authentication data, or {@code null} when not supplied
     * @param erase    whether the homeserver should erase account data, or {@code null} to use the server default
     * @param idServer identity server to notify, or {@code null} if not supplied
     * @return a future completed with identity-server unbind result, or {@code null} when no identity-server unbind
     *         result is returned
     * @throws MatrixException               if deactivation fails or additional user-interactive authentication is
     *                                           required
     * @throws UnsupportedOperationException if the client belongs to an application service; no request is sent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3accountdeactivate POST
     *       /_matrix/client/v3/account/deactivate
     */
    CompletableFuture<String> deactivateAccount(AuthenticationData auth, Boolean erase, String idServer);
}
