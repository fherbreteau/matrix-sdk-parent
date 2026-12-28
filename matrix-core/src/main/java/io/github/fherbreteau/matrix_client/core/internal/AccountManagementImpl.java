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
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v1/register/m.login.registration_token/validity")
                .queryParam("token", Objects.requireNonNull(token)).build();
        Response response = transport.get(uri, authentication.buildAuthenticationHeaders(false));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), AccountManagementValidityResponse.class).valid();
        }
        throw handler.handleException(response);
    }

    @Override
    public List<ThirdPartyIdentifier> getThirdPartyIdentifiers() {
        requireAccountManagement();
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/3pid").build();
        Response response = transport.get(uri, authentication.buildAuthenticationHeaders(true));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), AccountManagementThreePidsResponse.class).threepids();
        }
        throw handler.handleException(response);
    }

    @Override
    public RequestTokenResponse requestEmailValidationToken(EmailValidationRequest request) {
        requireAccountManagement();
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/3pid/email/requestToken").build();
        Response response = transport.post(uri, authentication.buildAuthenticationHeaders(false),
                codec.serialize(Objects.requireNonNull(request)));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), RequestTokenResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public RequestTokenResponse requestMsisdnValidationToken(MsisdnValidationRequest request) {
        requireAccountManagement();
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/3pid/msisdn/requestToken").build();
        Response response = transport.post(uri, authentication.buildAuthenticationHeaders(false),
                codec.serialize(Objects.requireNonNull(request)));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), RequestTokenResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public void addThirdPartyIdentifier(Add3pidRequest request) {
        requireAccountManagement();
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/3pid/add").build();
        Response response = transport.post(uri, authentication.buildAuthenticationHeaders(true),
                codec.serialize(Objects.requireNonNull(request)));
        if (response.isSuccess()) {
            return;
        }
        throw handler.handleUIAException(response);
    }

    @Override
    public void bindThirdPartyIdentifier(Bind3pidRequest request) {
        requireAccountManagement();
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/3pid/bind").build();
        Response response = transport.post(uri, authentication.buildAuthenticationHeaders(true),
                codec.serialize(Objects.requireNonNull(request)));
        if (response.isSuccess()) {
            return;
        }
        throw handler.handleUIAException(response);
    }

    @Override
    public IdServerUnbindResult deleteThirdPartyIdentifier(Delete3pidRequest request) {
        requireAccountManagement();
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/3pid/delete").build();
        Response response = transport.post(uri, authentication.buildAuthenticationHeaders(true),
                codec.serialize(Objects.requireNonNull(request)));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), AccountManagementUnbindResponse.class).idServerUnbindResult();
        }
        throw handler.handleUIAException(response);
    }

    @Override
    public IdServerUnbindResult unbindThirdPartyIdentifier(Unbind3pidRequest request) {
        requireAccountManagement();
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/3pid/unbind").build();
        Response response = transport.post(uri, authentication.buildAuthenticationHeaders(true),
                codec.serialize(Objects.requireNonNull(request)));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), AccountManagementUnbindResponse.class).idServerUnbindResult();
        }
        throw handler.handleUIAException(response);
    }

    private void requireAccountManagement() {
        if (applicationService) {
            throw new UnsupportedOperationException(
                    "Account management is not available to application service clients");
        }
    }
}
