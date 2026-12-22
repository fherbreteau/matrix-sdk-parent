package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.AdditionalAuthenticationRequiredMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.NotFoundMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RateLimitMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.AccountManagementThreePidsResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.AccountManagementUnbindResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.AccountManagementValidityResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.DeactivateAccountResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.internal.model.RegisterAvailableResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.RoomTagsBody;
import io.github.fherbreteau.matrix_client.core.internal.model.TagBody;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.account.Add3pidRequest;
import io.github.fherbreteau.matrix_client.model.account.Bind3pidRequest;
import io.github.fherbreteau.matrix_client.model.account.ChangePasswordRequest;
import io.github.fherbreteau.matrix_client.model.account.Delete3pidRequest;
import io.github.fherbreteau.matrix_client.model.account.DeactivateAccountRequest;
import io.github.fherbreteau.matrix_client.model.account.EmailAddress;
import io.github.fherbreteau.matrix_client.model.account.EmailValidationRequest;
import io.github.fherbreteau.matrix_client.model.account.IdServerUnbindResult;
import io.github.fherbreteau.matrix_client.model.account.MsisdnValidationRequest;
import io.github.fherbreteau.matrix_client.model.account.RegisterRequest;
import io.github.fherbreteau.matrix_client.model.account.RegisterResponse;
import io.github.fherbreteau.matrix_client.model.account.RequestTokenResponse;
import io.github.fherbreteau.matrix_client.model.account.ThirdPartyIdentifier;
import io.github.fherbreteau.matrix_client.model.account.ThirdPartyMedium;
import io.github.fherbreteau.matrix_client.model.account.Unbind3pidRequest;
import io.github.fherbreteau.matrix_client.model.account.WhoAmIResponse;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationResponse;
import io.github.fherbreteau.matrix_client.model.auth.LoginTokenResponse;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.openid.OpenIdTokenResponse;
import io.github.fherbreteau.matrix_client.model.room.MutualRoomsResponse;
import io.github.fherbreteau.matrix_client.model.userdirectory.UserDirectorySearchRequest;
import io.github.fherbreteau.matrix_client.model.userdirectory.UserDirectorySearchResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.LoginTokenRequest;
import io.github.fherbreteau.matrix_client.core.internal.model.ReportRequest;
import io.github.fherbreteau.matrix_client.model.events.account.Tag;
import java.util.concurrent.CompletableFuture;

class ManagementImplementationsTest {

    private static final URI BASE_URI = URI.create("https://matrix.example.org/root");
    private static final UserId USER_ID = UserId.of("@alice:example.org");
    private static final RoomId ROOM_ID = RoomId.of("!room:example.org");

    private final ScriptedCodec codec = new ScriptedCodec();
    private final CapturingTransport transport = new CapturingTransport();
    private final MatrixAuthentication authentication = new MatrixAuthentication() {
        @Override
        public boolean isAuthenticated() {
            return true;
        }

        @Override
        public Map<String, String> buildAuthenticationHeaders(boolean required) {
            return Map.of("Authorization", required ? "required" : "optional");
        }

        @Override
        public UserId userId() {
            return USER_ID;
        }
    };

    private AccountManagementImpl account;
    private UserManagementImpl user;
    private UserDataManagementImpl userData;
    private UserDirectoryManagementImpl directory;

    @BeforeEach
    void setUp() {
        account = new AccountManagementImpl(BASE_URI, transport, codec, authentication);
        user = new UserManagementImpl(BASE_URI, transport, codec, authentication);
        userData = new UserDataManagementImpl(BASE_URI, transport, codec, authentication);
        directory = new UserDirectoryManagementImpl(BASE_URI, transport, codec, authentication);
    }

    @Test
    void accountManagementSuccessfulCallsBuildRequestsAndDecodeResponses() {
        AccountManagementValidityResponse validity = new AccountManagementValidityResponse(true);
        codec.decoded(AccountManagementValidityResponse.class, validity);
        assertThat(account.isRegistrationTokenValid("a b")).isTrue();
        assertRequest(Method.GET, "/root/_matrix/client/v1/register/m.login.registration_token/validity?token=a%20b",
                null, "optional");

        ThirdPartyIdentifier identifier = new ThirdPartyIdentifier(Instant.EPOCH, "alice@example.org",
                ThirdPartyMedium.EMAIL, Instant.EPOCH);
        List<ThirdPartyIdentifier> identifiers = List.of(identifier);
        codec.decoded(AccountManagementThreePidsResponse.class, new AccountManagementThreePidsResponse(identifiers));
        assertThat(account.getThirdPartyIdentifiers()).isEqualTo(identifiers);
        assertRequest(Method.GET, "/root/_matrix/client/v3/account/3pid", null, "required");

        EmailValidationRequest emailRequest = new EmailValidationRequest("secret", EmailAddress.of("a@example.org"),
                null, null, null, 1);
        RequestTokenResponse tokenResponse = new RequestTokenResponse("sid-email", null);
        codec.decoded(RequestTokenResponse.class, tokenResponse).serialized(EmailValidationRequest.class, "email-body");
        assertThat(account.requestEmailValidationToken(emailRequest)).isSameAs(tokenResponse);
        assertRequest(Method.POST, "/root/_matrix/client/v3/account/3pid/email/requestToken", "email-body", "optional");

        MsisdnValidationRequest phoneRequest = new MsisdnValidationRequest("secret", "US", null, null, null,
                "+15550001", 2);
        codec.serialized(MsisdnValidationRequest.class, "phone-body");
        assertThat(account.requestMsisdnValidationToken(phoneRequest)).isSameAs(tokenResponse);
        assertRequest(Method.POST, "/root/_matrix/client/v3/account/3pid/msisdn/requestToken", "phone-body",
                "optional");

        Add3pidRequest addRequest = new Add3pidRequest(null, "secret", "sid");
        codec.serialized(Add3pidRequest.class, "add-body");
        account.addThirdPartyIdentifier(addRequest);
        assertRequest(Method.POST, "/root/_matrix/client/v3/account/3pid/add", "add-body", "required");

        Bind3pidRequest bindRequest = new Bind3pidRequest("secret", "id-token", "identity.example.org", "sid");
        codec.serialized(Bind3pidRequest.class, "bind-body");
        account.bindThirdPartyIdentifier(bindRequest);
        assertRequest(Method.POST, "/root/_matrix/client/v3/account/3pid/bind", "bind-body", "required");

        IdServerUnbindResult unbindResult = IdServerUnbindResult.SUCCESS;
        codec.decoded(AccountManagementUnbindResponse.class, new AccountManagementUnbindResponse(unbindResult))
                .serialized(Delete3pidRequest.class, "delete-body");
        assertThat(account
                .deleteThirdPartyIdentifier(new Delete3pidRequest("alice@example.org", null, ThirdPartyMedium.EMAIL)))
                .isEqualTo(unbindResult);
        assertRequest(Method.POST, "/root/_matrix/client/v3/account/3pid/delete", "delete-body", "required");

        codec.serialized(Unbind3pidRequest.class, "unbind-body");
        assertThat(account
                .unbindThirdPartyIdentifier(new Unbind3pidRequest("alice@example.org", null, ThirdPartyMedium.EMAIL)))
                .isEqualTo(unbindResult);
        assertRequest(Method.POST, "/root/_matrix/client/v3/account/3pid/unbind", "unbind-body", "required");
    }

    @Test
    void accountManagementPropagatesRegularAndUiaErrors() {
        codec.decoded(ErrorBody.class, new ErrorBody("M_FORBIDDEN", "Denied", null));
        transport.respond(403, "error");
        assertThatExceptionOfType(ForbiddenMatrixException.class).isThrownBy(account::getThirdPartyIdentifiers);

        AuthenticationResponse challenge = new AuthenticationResponse(List.of(), null, null,
                List.of(new AuthenticationResponse.FlowInformation(List.of("m.login.password"))), Map.of(), "session");
        codec.decoded(AuthenticationResponse.class, challenge);
        transport.respond(401, "challenge");
        Add3pidRequest request = new Add3pidRequest(null, "secret", "sid");
        assertThatExceptionOfType(AdditionalAuthenticationRequiredMatrixException.class).isThrownBy(() -> {
            account.addThirdPartyIdentifier(request);
        });

        codec.decoded(ErrorBody.class, new ErrorBody("M_LIMIT_EXCEEDED", "Slow down", 1500L));
        transport.respond(429, "rate-limit");
        EmailValidationRequest emailRequest = new EmailValidationRequest("secret", EmailAddress.of("a@example.org"),
                null, null, null, 1);
        assertThatExceptionOfType(RateLimitMatrixException.class).isThrownBy(() -> {
            account.requestEmailValidationToken(emailRequest);
        });
    }

    @Test
    void userManagementSuccessfulCallsBuildRequestsAndDecodeResponses() {
        RegisterRequest registerRequest = new RegisterRequest(null, null, false, null, "password", null, null, "alice");
        RegisterResponse registerResponse = new RegisterResponse("access", DeviceId.of("DEVICE"), null, null, null,
                USER_ID);
        codec.serialized(RegisterRequest.class, "register-body").decoded(RegisterResponse.class, registerResponse);
        assertThat(user.registerGuest(registerRequest)).isSameAs(registerResponse);
        assertRequest(Method.POST, "/root/_matrix/client/v3/register?kind=guest", "register-body", "optional");

        codec.decoded(RegisterAvailableResponse.class, new RegisterAvailableResponse(true));
        assertThat(user.checkAvailable("alice smith")).isTrue();
        assertRequest(Method.GET, "/root/_matrix/client/v3/register/available?username=alice%20smith", null,
                "optional");

        RequestTokenResponse tokenResponse = new RequestTokenResponse("sid", URI.create("https://id.example/submit"));
        codec.decoded(RequestTokenResponse.class, tokenResponse).serialized(EmailValidationRequest.class, "email-body");
        assertThat(user.requestTokenForEmail("secret", EmailAddress.of("a@example.org"), null, null, null, 1))
                .isSameAs(tokenResponse);
        assertRequest(Method.POST, "/root/_matrix/client/v3/register/email/requestToken", "email-body", "optional");

        codec.serialized(MsisdnValidationRequest.class, "phone-body");
        assertThat(user.requestTokenForMsisdn("secret", "US", "+15550001", null, null, null, 1))
                .isSameAs(tokenResponse);
        assertRequest(Method.POST, "/root/_matrix/client/v3/register/msisdn/requestToken", "phone-body", "optional");

        AuthenticationData authData = new AuthenticationData("m.login.password", "session", Map.of("password", "pw"));
        codec.serialized(ChangePasswordRequest.class, "password-body");
        user.changePassword(authData, true, "new-password");
        assertRequest(Method.POST, "/root/_matrix/client/v3/account/password", "password-body", "optional");

        OpenIdTokenResponse openId = new OpenIdTokenResponse("openid", Duration.ofSeconds(60), "example.org", "Bearer");
        codec.decoded(OpenIdTokenResponse.class, openId);
        assertThat(user.requestOpenIdToken(USER_ID)).isSameAs(openId);
        assertRequest(Method.POST, "/root/_matrix/client/v3/user/%40alice%3Aexample.org/openid/request_token", "{}",
                "required");

        codec.serialized(ReportRequest.class, "report-body");
        user.report(USER_ID, "abuse");
        assertRequest(Method.POST, "/root/_matrix/client/v3/users/%40alice%3Aexample.org/report", "report-body",
                "required");

        codec.serialized(EmailValidationRequest.class, "reset-email-body");
        assertThat(user.resetPasswordForEmail("secret", EmailAddress.of("a@example.org"), null, null, null, 3))
                .isSameAs(tokenResponse);
        assertRequest(Method.POST, "/root/_matrix/client/v3/account/password/email/requestToken", "reset-email-body",
                "optional");

        codec.serialized(MsisdnValidationRequest.class, "reset-phone-body");
        assertThat(user.resetPasswordForMsisdn("secret", "US", "+15550001", null, null, null, 4))
                .isSameAs(tokenResponse);
        assertRequest(Method.POST, "/root/_matrix/client/v3/account/password/msisdn/requestToken", "reset-phone-body",
                "optional");

        codec.serialized(DeactivateAccountRequest.class, "deactivate-body");
        codec.decoded(DeactivateAccountResponse.class, new DeactivateAccountResponse("success"));
        assertThat(user.deactivateAccount(authData, true, "identity.example.org")).isEqualTo("success");
        assertRequest(Method.POST, "/root/_matrix/client/v3/account/deactivate", "deactivate-body", "optional");
    }

    @Test
    void userManagementPropagatesOrdinaryAndUiaErrors() {
        codec.decoded(AuthenticationResponse.class,
                new AuthenticationResponse(List.of(), null, null, List.of(), Map.of(), "session"));
        transport.respond(401, "challenge");
        RegisterRequest request = new RegisterRequest(null, null, null, null, null, null, null, null);
        assertThatExceptionOfType(AdditionalAuthenticationRequiredMatrixException.class).isThrownBy(() -> {
            user.register("user", request);
        });

        codec.decoded(ErrorBody.class, new ErrorBody("M_NOT_FOUND", "Missing", null));
        transport.respond(404, "error");
        assertThatExceptionOfType(NotFoundMatrixException.class).isThrownBy(() -> user.checkAvailable("alice"));

        transport.respond(401, "challenge");
        assertThatExceptionOfType(AdditionalAuthenticationRequiredMatrixException.class)
                .isThrownBy(() -> user.changePassword(null, null, "password"));

        transport.respond(401, "challenge");
        assertThatExceptionOfType(AdditionalAuthenticationRequiredMatrixException.class)
                .isThrownBy(() -> user.deactivateAccount(null, null, null));
    }

    @Test
    void userDataManagementSuccessfulCallsBuildRequestsAndDecodeResponses() {
        Map<String, Object> content = Map.of("custom", "value");
        codec.decoded(Map.class, content);
        UnknownEventContent accountContent = (UnknownEventContent) userData.getAccountData("org.example/data");
        assertThat(accountContent.type()).isEqualTo("org.example/data");
        assertThat(accountContent.content()).isEqualTo(content);
        assertRequest(Method.GET, "/root/_matrix/client/v3/user/%40alice%3Aexample.org/account_data/org.example%2Fdata",
                null, "required");

        UnknownEventContent event = new UnknownEventContent("org.example.data", content);
        codec.serialized(Map.class, "event-body");
        userData.setAccountData(event);
        assertRequest(Method.PUT, "/root/_matrix/client/v3/user/%40alice%3Aexample.org/account_data/org.example.data",
                "event-body", "required");

        codec.decoded(Map.class, content);
        assertThat(((UnknownEventContent) userData.getRoomAccountData(ROOM_ID, "org.example.data")).content())
                .isEqualTo(content);
        assertRequest(Method.GET,
                "/root/_matrix/client/v3/user/%40alice%3Aexample.org/rooms/%21room%3Aexample.org/account_data/org.example.data",
                null, "required");

        userData.setRoomAccountData(ROOM_ID, event);
        assertRequest(Method.PUT,
                "/root/_matrix/client/v3/user/%40alice%3Aexample.org/rooms/%21room%3Aexample.org/account_data/org.example.data",
                "event-body", "required");

        Map<String, Tag> roomTags = Map.of();
        codec.decoded(RoomTagsBody.class, new RoomTagsBody(roomTags));
        assertThat(userData.getRoomTags(ROOM_ID)).isEqualTo(roomTags);
        assertRequest(Method.GET,
                "/root/_matrix/client/v3/user/%40alice%3Aexample.org/rooms/%21room%3Aexample.org/tags", null,
                "required");

        codec.serialized(TagBody.class, "tag-body");
        userData.addRoomTag(ROOM_ID, "custom tag", 0.25);
        assertRequest(Method.PUT,
                "/root/_matrix/client/v3/user/%40alice%3Aexample.org/rooms/%21room%3Aexample.org/tags/custom%20tag",
                "tag-body", "required");

        userData.removeRoomTag(ROOM_ID, "custom tag");
        assertRequest(Method.DELETE,
                "/root/_matrix/client/v3/user/%40alice%3Aexample.org/rooms/%21room%3Aexample.org/tags/custom%20tag",
                null, "required");

        AuthenticationData authData = new AuthenticationData("m.login.password", null, Map.of());
        LoginTokenResponse loginToken = new LoginTokenResponse(Duration.ofSeconds(30), "login-token");
        codec.serialized(LoginTokenRequest.class, "login-token-body").decoded(LoginTokenResponse.class, loginToken);
        assertThat(userData.getLoginToken(authData)).isSameAs(loginToken);
        assertRequest(Method.POST, "/root/_matrix/client/v1/login/get_token", "login-token-body", "required");

        WhoAmIResponse whoAmI = new WhoAmIResponse(null, false, USER_ID);
        codec.decoded(WhoAmIResponse.class, whoAmI);
        assertThat(userData.whoAmI()).isSameAs(whoAmI);
        assertRequest(Method.GET, "/root/_matrix/client/v3/account/whoami", null, "required");
    }

    @Test
    void userDataManagementRejectsMismatchedUnknownContentAndPropagatesErrors() {
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> userData.setAccountData(null));

        codec.decoded(ErrorBody.class, new ErrorBody("M_FORBIDDEN", "Denied", null));
        transport.respond(403, "error");
        assertThatExceptionOfType(ForbiddenMatrixException.class).isThrownBy(userData::whoAmI);

        codec.decoded(AuthenticationResponse.class,
                new AuthenticationResponse(List.of(), null, null, List.of(), Map.of(), "session"));
        transport.respond(401, "challenge");
        AuthenticationData data = new AuthenticationData("m.login.password", null, Map.of());
        assertThatExceptionOfType(AdditionalAuthenticationRequiredMatrixException.class).isThrownBy(() -> {
            userData.getLoginToken(data);
        });
    }

    @Test
    void userDirectoryCallsIncludeOptionalPaginationAndDecodeResponses() {
        UserDirectorySearchRequest search = new UserDirectorySearchRequest("alice", 5);
        UserDirectorySearchResponse searchResponse = new UserDirectorySearchResponse(List.of(), false);
        codec.serialized(UserDirectorySearchRequest.class, "search-body").decoded(UserDirectorySearchResponse.class,
                searchResponse);
        assertThat(directory.search(search)).isSameAs(searchResponse);
        assertRequest(Method.POST, "/root/_matrix/client/v3/user_directory/search", "search-body", "required");

        MutualRoomsResponse mutualRooms = new MutualRoomsResponse(1, List.of(ROOM_ID), null);
        codec.decoded(MutualRoomsResponse.class, mutualRooms);
        assertThat(directory.getMutualRooms(USER_ID, null, null)).isSameAs(mutualRooms);
        assertRequest(Method.GET, "/root/_matrix/client/v1/mutual_rooms?user_id=%40alice%3Aexample.org", null,
                "required");

        directory.getMutualRooms(USER_ID, "next page", 20);
        assertRequest(Method.GET,
                "/root/_matrix/client/v1/mutual_rooms?user_id=%40alice%3Aexample.org&from=next%20page&limit=20", null,
                "required");
    }

    @Test
    void userDirectoryPropagatesErrors() {
        codec.decoded(ErrorBody.class, new ErrorBody("M_FORBIDDEN", "Denied", null));
        transport.respond(403, "error");
        UserDirectorySearchRequest request = new UserDirectorySearchRequest("alice", null);
        assertThatExceptionOfType(ForbiddenMatrixException.class).isThrownBy(() -> {
            directory.search(request);
        });

        transport.respond(403, "error");
        assertThatExceptionOfType(ForbiddenMatrixException.class)
                .isThrownBy(() -> directory.getMutualRooms(USER_ID, null, null));
    }

    private void assertRequest(Method method, String relativeUri, String body, String authorization) {
        Request request = transport.lastRequest();
        assertThat(request.method()).isEqualTo(method);
        assertThat(request.url()).isEqualTo(URI.create("https://matrix.example.org" + relativeUri));
        assertThat(request.body()).isEqualTo(body);
        assertThat(request.headers()).containsEntry("Authorization", authorization);
    }

    private static final class CapturingTransport implements Transport {
        private final List<Request> requests = new ArrayList<>();
        private final Queue<Response> responses = new ArrayDeque<>();

        void respond(int status, String body) {
            responses.add(new Response(status, Map.of(), body));
        }

        Request lastRequest() {
            return requests.get(requests.size() - 1);
        }

        @Override
        public Response execute(Request request) {
            requests.add(request);
            return responses.isEmpty() ? new Response(200, Map.of(), "success") : responses.remove();
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            return CompletableFuture.completedFuture(execute(request));
        }
    }

    private static final class ScriptedCodec implements JsonCodec {
        private final Map<Class<?>, Object> deserialized = new HashMap<>();
        private final Map<Class<?>, String> serialized = new HashMap<>();

        ScriptedCodec decoded(Class<?> type, Object value) {
            deserialized.put(type, value);
            return this;
        }

        ScriptedCodec serialized(Class<?> type, String value) {
            serialized.put(type, value);
            return this;
        }

        @Override
        public <T> T deserialize(String json, Class<T> type) {
            return type.cast(deserialized.get(type));
        }

        @Override
        public <T> String serialize(T value) {
            return serialized.entrySet().stream().filter(entry -> entry.getKey().isInstance(value))
                    .map(Map.Entry::getValue).findFirst().orElse(null);
        }
    }
}
