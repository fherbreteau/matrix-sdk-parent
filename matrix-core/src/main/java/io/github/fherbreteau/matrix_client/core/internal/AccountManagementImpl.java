package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.List;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.AccountManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.AccountManagementThreePidsResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.AccountManagementUnbindResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.AccountManagementValidityResponse;
import io.github.fherbreteau.matrix_client.core.transport.Response;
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

public class AccountManagementImpl implements AccountManagement {

    private final URI baseUri;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;
    private final boolean applicationService;

    public AccountManagementImpl(URI baseUri, Transport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this(baseUri, transport, codec, authentication, false);
    }

    AccountManagementImpl(URI baseUri, Transport transport, JsonCodec codec, MatrixAuthentication authentication,
            boolean applicationService) {
        this.baseUri = Objects.requireNonNull(baseUri);
        this.transport = Objects.requireNonNull(transport);
        this.codec = Objects.requireNonNull(codec);
        this.authentication = Objects.requireNonNull(authentication);
        handler = new ErrorHandler(codec);
        this.applicationService = applicationService;
    }

    @Override
    public boolean isRegistrationTokenValid(String token) {
        return isRegistrationTokenValidCall(token).execute(transport);
    }

    ApiCall<Boolean> isRegistrationTokenValidCall(String token) {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v1/register/m.login.registration_token/validity")
                .queryParam("token", Objects.requireNonNull(token)).build();
        return ApiCall.get(uri, authentication.buildAuthenticationHeaders(false), response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), AccountManagementValidityResponse.class).valid();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public List<ThirdPartyIdentifier> getThirdPartyIdentifiers() {
        return getThirdPartyIdentifiersCall().execute(transport);
    }

    ApiCall<List<ThirdPartyIdentifier>> getThirdPartyIdentifiersCall() {
        requireAccountManagement();
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/3pid").build();
        return ApiCall.get(uri, authentication.buildAuthenticationHeaders(true), response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), AccountManagementThreePidsResponse.class).threepids();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public RequestTokenResponse requestEmailValidationToken(EmailValidationRequest request) {
        return requestEmailValidationTokenCall(request).execute(transport);
    }

    ApiCall<RequestTokenResponse> requestEmailValidationTokenCall(EmailValidationRequest request) {
        requireAccountManagement();
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/3pid/email/requestToken").build();
        return ApiCall.post(uri, authentication.buildAuthenticationHeaders(false),
                codec.serialize(Objects.requireNonNull(request)), response -> {
                    if (response.isSuccess()) {
                        return codec.deserialize(response.body(), RequestTokenResponse.class);
                    }
                    throw handler.handleException(response);
                });
    }

    @Override
    public RequestTokenResponse requestMsisdnValidationToken(MsisdnValidationRequest request) {
        return requestMsisdnValidationTokenCall(request).execute(transport);
    }

    ApiCall<RequestTokenResponse> requestMsisdnValidationTokenCall(MsisdnValidationRequest request) {
        requireAccountManagement();
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/3pid/msisdn/requestToken").build();
        return ApiCall.post(uri, authentication.buildAuthenticationHeaders(false),
                codec.serialize(Objects.requireNonNull(request)), response -> {
                    if (response.isSuccess()) {
                        return codec.deserialize(response.body(), RequestTokenResponse.class);
                    }
                    throw handler.handleException(response);
                });
    }

    @Override
    public void addThirdPartyIdentifier(Add3pidRequest request) {
        addThirdPartyIdentifierCall(request).execute(transport);
    }

    ApiCall<Void> addThirdPartyIdentifierCall(Add3pidRequest request) {
        requireAccountManagement();
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/3pid/add").build();
        return ApiCall.post(uri, authentication.buildAuthenticationHeaders(true),
                codec.serialize(Objects.requireNonNull(request)), response -> {
                    if (response.isSuccess()) {
                        return null;
                    }
                    throw handler.handleUIAException(response);
                });
    }

    @Override
    public void bindThirdPartyIdentifier(Bind3pidRequest request) {
        bindThirdPartyIdentifierCall(request).execute(transport);
    }

    ApiCall<Void> bindThirdPartyIdentifierCall(Bind3pidRequest request) {
        requireAccountManagement();
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/3pid/bind").build();
        return ApiCall.post(uri, authentication.buildAuthenticationHeaders(true),
                codec.serialize(Objects.requireNonNull(request)), response -> {
                    if (response.isSuccess()) {
                        return null;
                    }
                    throw handler.handleUIAException(response);
                });
    }

    @Override
    public IdServerUnbindResult deleteThirdPartyIdentifier(Delete3pidRequest request) {
        return deleteThirdPartyIdentifierCall(request).execute(transport);
    }

    ApiCall<IdServerUnbindResult> deleteThirdPartyIdentifierCall(Delete3pidRequest request) {
        requireAccountManagement();
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/3pid/delete").build();
        return ApiCall.post(uri, authentication.buildAuthenticationHeaders(true),
                codec.serialize(Objects.requireNonNull(request)), response -> {
                    if (response.isSuccess()) {
                        return codec.deserialize(response.body(), AccountManagementUnbindResponse.class)
                                .idServerUnbindResult();
                    }
                    throw handler.handleUIAException(response);
                });
    }

    @Override
    public IdServerUnbindResult unbindThirdPartyIdentifier(Unbind3pidRequest request) {
        return unbindThirdPartyIdentifierCall(request).execute(transport);
    }

    ApiCall<IdServerUnbindResult> unbindThirdPartyIdentifierCall(Unbind3pidRequest request) {
        requireAccountManagement();
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/3pid/unbind").build();
        return ApiCall.post(uri, authentication.buildAuthenticationHeaders(true),
                codec.serialize(Objects.requireNonNull(request)), response -> {
                    if (response.isSuccess()) {
                        return codec.deserialize(response.body(), AccountManagementUnbindResponse.class)
                                .idServerUnbindResult();
                    }
                    throw handler.handleUIAException(response);
                });
    }

    private void requireAccountManagement() {
        if (applicationService) {
            throw new UnsupportedOperationException(
                    "Account management is not available to application service clients");
        }
    }
}
