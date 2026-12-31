package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.UserManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.DeactivateAccountResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.RegisterAvailableResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.ReportRequest;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.account.ChangePasswordRequest;
import io.github.fherbreteau.matrix_client.model.account.DeactivateAccountRequest;
import io.github.fherbreteau.matrix_client.model.account.EmailAddress;
import io.github.fherbreteau.matrix_client.model.account.EmailValidationRequest;
import io.github.fherbreteau.matrix_client.model.account.MsisdnValidationRequest;
import io.github.fherbreteau.matrix_client.model.account.RegisterRequest;
import io.github.fherbreteau.matrix_client.model.account.RegisterResponse;
import io.github.fherbreteau.matrix_client.model.account.RequestTokenResponse;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.openid.OpenIdTokenResponse;
import java.util.Objects;

/**
 * UserManagementImpl
 */
public class UserManagementImpl implements UserManagement {

    private final URI baseUri;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;
    private final boolean applicationService;

    public UserManagementImpl(URI baseUri, Transport transport, JsonCodec codec, MatrixAuthentication authentication) {
        this(baseUri, transport, codec, authentication, false);
    }

    UserManagementImpl(URI baseUri, Transport transport, JsonCodec codec, MatrixAuthentication authentication,
            boolean applicationService) {
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
        this.applicationService = applicationService;
    }

    @Override
    public RegisterResponse register(String kind, RegisterRequest request) {
        return registerCall(kind, request).execute(transport);
    }

    ApiCall<RegisterResponse> registerCall(String kind, RegisterRequest request) {
        URI registerUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/register").queryParam("kind", kind)
                .build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        String body = codec.serialize(request);
        return ApiCall.post(registerUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), RegisterResponse.class);
            }
            throw handler.handleUIAException(response);
        });
    }

    @Override
    public boolean checkAvailable(String username) {
        return checkAvailableCall(username).execute(transport);
    }

    ApiCall<Boolean> checkAvailableCall(String username) {
        URI registerUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/register/available")
                .queryParam("username", username).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        return ApiCall.get(registerUri, authHeaders, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), RegisterAvailableResponse.class).available();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public RequestTokenResponse requestTokenForEmail(String clientSecret, EmailAddress email, String idAccessToken,
            String idServer, URI nextLink, int sendAttempt) {
        return requestTokenForEmailCall(clientSecret, email, idAccessToken, idServer, nextLink, sendAttempt)
                .execute(transport);
    }

    ApiCall<RequestTokenResponse> requestTokenForEmailCall(String clientSecret, EmailAddress email,
            String idAccessToken, String idServer, URI nextLink, int sendAttempt) {
        URI requestTokenUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/register/email/requestToken")
                .build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        EmailValidationRequest input = new EmailValidationRequest(clientSecret, email, idAccessToken, idServer,
                nextLink, sendAttempt);
        String body = codec.serialize(input);
        return ApiCall.post(requestTokenUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), RequestTokenResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public RequestTokenResponse requestTokenForMsisdn(String clientSecret, String country, String phoneNumber,
            String idAccessToken, String idServer, URI nextLink, int sendAttempt) {
        return requestTokenForMsisdnCall(clientSecret, country, phoneNumber, idAccessToken, idServer, nextLink,
                sendAttempt).execute(transport);
    }

    ApiCall<RequestTokenResponse> requestTokenForMsisdnCall(String clientSecret, String country, String phoneNumber,
            String idAccessToken, String idServer, URI nextLink, int sendAttempt) {
        URI requestTokenUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/register/msisdn/requestToken")
                .build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        MsisdnValidationRequest input = new MsisdnValidationRequest(clientSecret, country, idAccessToken, idServer,
                nextLink, phoneNumber, sendAttempt);
        String body = codec.serialize(input);
        return ApiCall.post(requestTokenUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), RequestTokenResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void changePassword(AuthenticationData auth, Boolean logoutDevices, String newPassword) {
        changePasswordCall(auth, logoutDevices, newPassword).execute(transport);
    }

    ApiCall<Void> changePasswordCall(AuthenticationData auth, Boolean logoutDevices, String newPassword) {
        requireAccountManagement();
        URI changeUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/password").build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        ChangePasswordRequest input = new ChangePasswordRequest(auth, logoutDevices, newPassword);
        String body = codec.serialize(input);
        return ApiCall.post(changeUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleUIAException(response);
        });
    }

    @Override
    public OpenIdTokenResponse requestOpenIdToken(UserId userId) {
        return requestOpenIdTokenCall(userId).execute(transport);
    }

    ApiCall<OpenIdTokenResponse> requestOpenIdTokenCall(UserId userId) {
        URI tokenUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/user/{userId}/openid/request_token", Objects.requireNonNull(userId)).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.post(tokenUri, authHeaders, "{}", response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), OpenIdTokenResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void report(UserId userId, String reason) {
        reportCall(userId, reason).execute(transport);
    }

    ApiCall<Void> reportCall(UserId userId, String reason) {
        URI reportUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/users/{userId}/report", userId).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        String body = codec.serialize(new ReportRequest(-100, reason));
        return ApiCall.post(reportUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public RequestTokenResponse resetPasswordForEmail(String clientSecret, EmailAddress email, String idAccessToken,
            String idServer, URI nextLink, int sendAttempt) {
        return resetPasswordForEmailCall(clientSecret, email, idAccessToken, idServer, nextLink, sendAttempt)
                .execute(transport);
    }

    ApiCall<RequestTokenResponse> resetPasswordForEmailCall(String clientSecret, EmailAddress email,
            String idAccessToken, String idServer, URI nextLink, int sendAttempt) {
        requireAccountManagement();
        URI requestTokenUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/account/password/email/requestToken").build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        EmailValidationRequest input = new EmailValidationRequest(clientSecret, email, idAccessToken, idServer,
                nextLink, sendAttempt);
        String body = codec.serialize(input);
        return ApiCall.post(requestTokenUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), RequestTokenResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public RequestTokenResponse resetPasswordForMsisdn(String clientSecret, String country, String phoneNumber,
            String idAccessToken, String idServer, URI nextLink, int sendAttempt) {
        return resetPasswordForMsisdnCall(clientSecret, country, phoneNumber, idAccessToken, idServer, nextLink,
                sendAttempt).execute(transport);
    }

    ApiCall<RequestTokenResponse> resetPasswordForMsisdnCall(String clientSecret, String country, String phoneNumber,
            String idAccessToken, String idServer, URI nextLink, int sendAttempt) {
        requireAccountManagement();
        URI requestTokenUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/account/password/msisdn/requestToken").build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        MsisdnValidationRequest input = new MsisdnValidationRequest(clientSecret, country, idAccessToken, idServer,
                nextLink, phoneNumber, sendAttempt);
        String body = codec.serialize(input);
        return ApiCall.post(requestTokenUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), RequestTokenResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public String deactivateAccount(AuthenticationData auth, Boolean erase, String idServer) {
        return deactivateAccountCall(auth, erase, idServer).execute(transport);
    }

    ApiCall<String> deactivateAccountCall(AuthenticationData auth, Boolean erase, String idServer) {
        requireAccountManagement();
        URI deactivateUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/deactivate").build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        DeactivateAccountRequest input = new DeactivateAccountRequest(auth, erase, idServer);
        String body = codec.serialize(input);
        return ApiCall.post(deactivateUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), DeactivateAccountResponse.class).idServerUnbindResult();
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
