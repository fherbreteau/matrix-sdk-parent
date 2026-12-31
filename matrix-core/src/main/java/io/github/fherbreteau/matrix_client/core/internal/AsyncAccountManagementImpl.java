package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncAccountManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.account.Add3pidRequest;
import io.github.fherbreteau.matrix_client.model.account.Bind3pidRequest;
import io.github.fherbreteau.matrix_client.model.account.Delete3pidRequest;
import io.github.fherbreteau.matrix_client.model.account.EmailValidationRequest;
import io.github.fherbreteau.matrix_client.model.account.IdServerUnbindResult;
import io.github.fherbreteau.matrix_client.model.account.MsisdnValidationRequest;
import io.github.fherbreteau.matrix_client.model.account.RequestTokenResponse;
import io.github.fherbreteau.matrix_client.model.account.ThirdPartyIdentifier;
import io.github.fherbreteau.matrix_client.model.account.Unbind3pidRequest;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link AccountManagementImpl} without blocking. Thread-safe. */
final class AsyncAccountManagementImpl implements AsyncAccountManagement {

    private final AccountManagementImpl delegate;
    private final Transport transport;

    AsyncAccountManagementImpl(AccountManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<Boolean> isRegistrationTokenValid(String token) {
        return ApiCall.async(transport, () -> delegate.isRegistrationTokenValidCall(token));
    }

    @Override
    public CompletableFuture<List<ThirdPartyIdentifier>> getThirdPartyIdentifiers() {
        return ApiCall.async(transport, delegate::getThirdPartyIdentifiersCall);
    }

    @Override
    public CompletableFuture<RequestTokenResponse> requestEmailValidationToken(EmailValidationRequest request) {
        return ApiCall.async(transport, () -> delegate.requestEmailValidationTokenCall(request));
    }

    @Override
    public CompletableFuture<RequestTokenResponse> requestMsisdnValidationToken(MsisdnValidationRequest request) {
        return ApiCall.async(transport, () -> delegate.requestMsisdnValidationTokenCall(request));
    }

    @Override
    public CompletableFuture<Void> addThirdPartyIdentifier(Add3pidRequest request) {
        return ApiCall.async(transport, () -> delegate.addThirdPartyIdentifierCall(request));
    }

    @Override
    public CompletableFuture<Void> bindThirdPartyIdentifier(Bind3pidRequest request) {
        return ApiCall.async(transport, () -> delegate.bindThirdPartyIdentifierCall(request));
    }

    @Override
    public CompletableFuture<IdServerUnbindResult> deleteThirdPartyIdentifier(Delete3pidRequest request) {
        return ApiCall.async(transport, () -> delegate.deleteThirdPartyIdentifierCall(request));
    }

    @Override
    public CompletableFuture<IdServerUnbindResult> unbindThirdPartyIdentifier(Unbind3pidRequest request) {
        return ApiCall.async(transport, () -> delegate.unbindThirdPartyIdentifierCall(request));
    }
}
