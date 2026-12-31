package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncUserManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.account.EmailAddress;
import io.github.fherbreteau.matrix_client.model.account.RegisterRequest;
import io.github.fherbreteau.matrix_client.model.account.RegisterResponse;
import io.github.fherbreteau.matrix_client.model.account.RequestTokenResponse;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.openid.OpenIdTokenResponse;
import java.net.URI;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link UserManagementImpl} without blocking. Thread-safe. */
final class AsyncUserManagementImpl implements AsyncUserManagement {

    private final UserManagementImpl delegate;
    private final Transport transport;

    AsyncUserManagementImpl(UserManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<RegisterResponse> register(String kind, RegisterRequest request) {
        return ApiCall.async(transport, () -> delegate.registerCall(kind, request));
    }

    @Override
    public CompletableFuture<Boolean> checkAvailable(String username) {
        return ApiCall.async(transport, () -> delegate.checkAvailableCall(username));
    }

    @Override
    public CompletableFuture<RequestTokenResponse> requestTokenForEmail(String clientSecret, EmailAddress email,
            String idAccessToken, String idServer, URI nextLink, int sendAttempt) {
        return ApiCall.async(transport, () -> delegate.requestTokenForEmailCall(clientSecret, email, idAccessToken,
                idServer, nextLink, sendAttempt));
    }

    @Override
    public CompletableFuture<RequestTokenResponse> requestTokenForMsisdn(String clientSecret, String country,
            String phoneNumber, String idAccessToken, String idServer, URI nextLink, int sendAttempt) {
        return ApiCall.async(transport, () -> delegate.requestTokenForMsisdnCall(clientSecret, country, phoneNumber,
                idAccessToken, idServer, nextLink, sendAttempt));
    }

    @Override
    public CompletableFuture<Void> changePassword(AuthenticationData auth, Boolean logoutDevices, String newPassword) {
        return ApiCall.async(transport, () -> delegate.changePasswordCall(auth, logoutDevices, newPassword));
    }

    @Override
    public CompletableFuture<OpenIdTokenResponse> requestOpenIdToken(UserId userId) {
        return ApiCall.async(transport, () -> delegate.requestOpenIdTokenCall(userId));
    }

    @Override
    public CompletableFuture<Void> report(UserId userId, String reason) {
        return ApiCall.async(transport, () -> delegate.reportCall(userId, reason));
    }

    @Override
    public CompletableFuture<RequestTokenResponse> resetPasswordForEmail(String clientSecret, EmailAddress email,
            String idAccessToken, String idServer, URI nextLink, int sendAttempt) {
        return ApiCall.async(transport, () -> delegate.resetPasswordForEmailCall(clientSecret, email, idAccessToken,
                idServer, nextLink, sendAttempt));
    }

    @Override
    public CompletableFuture<RequestTokenResponse> resetPasswordForMsisdn(String clientSecret, String country,
            String phoneNumber, String idAccessToken, String idServer, URI nextLink, int sendAttempt) {
        return ApiCall.async(transport, () -> delegate.resetPasswordForMsisdnCall(clientSecret, country, phoneNumber,
                idAccessToken, idServer, nextLink, sendAttempt));
    }

    @Override
    public CompletableFuture<String> deactivateAccount(AuthenticationData auth, Boolean erase, String idServer) {
        return ApiCall.async(transport, () -> delegate.deactivateAccountCall(auth, erase, idServer));
    }
}
