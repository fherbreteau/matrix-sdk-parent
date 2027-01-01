package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.UserDataManagement;
import io.github.fherbreteau.matrix_client.core.exception.AdditionalAuthenticationRequiredMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport;
import io.github.fherbreteau.matrix_client.model.account.Delete3pidRequest;
import io.github.fherbreteau.matrix_client.model.account.ThirdPartyMedium;
import io.github.fherbreteau.matrix_client.model.account.Unbind3pidRequest;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.openid.OpenIdTokenResponse;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Feature;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.RequiresFeatures;
import io.github.fherbreteau.matrix_client.test.homeserver.TestUser;

/** Registration, sessions and the account of a user. */
@BaselineMatrix
class SessionSynapseIntegrationTest {

    @Test
    void registersAUserAndLogsThemIn(Homeserver server) {
        String username = Homeserver.unique("taken");
        assertThat(server.anonymous().userManagement().checkAvailable(username)).isTrue();

        TestUser user = server.register();
        MatrixException taken = catchThrowableOfType(MatrixException.class,
                () -> server.anonymous().userManagement().checkAvailable(user.localpart()));
        assertThat(taken.getCode()).isEqualTo("M_USER_IN_USE");

        assertThat(user.client().userDataManagement().whoAmI().userId()).isEqualTo(user.userId());
        assertThat(user.client().userDataManagement().whoAmI().deviceId()).isNotNull();
    }

    @Test
    @RequiresFeatures(Feature.REFRESH_TOKENS)
    void refreshesAnAccessTokenWhichTheServerRefuses(Homeserver server) {
        TestUser user = server.register();
        SpoiledToken transport = new SpoiledToken();
        MatrixClient client = server.closedAfterwards(server.factory().transport(server.recording(transport))
                .withUsernamePassword(user.localpart(), user.password(), true).build());
        client.userDataManagement().whoAmI();

        transport.spoil.set(true);

        assertThat(client.userDataManagement().whoAmI().userId()).isEqualTo(user.userId());
        assertThat(transport.refused).isTrue();
    }

    @Test
    void endsOneSession(Homeserver server) {
        TestUser user = loggedIn(server);
        MatrixClient other = server.client(user.localpart(), user.password());
        String deviceId = other.userDataManagement().whoAmI().deviceId().value();

        other.logout();

        assertThat(user.client().deviceManagement().listDevices()).isNotEmpty()
                .noneMatch(device -> device.deviceId().value().equals(deviceId));
    }

    @Test
    void endsEverySession(Homeserver server) {
        TestUser user = loggedIn(server);
        MatrixClient other = server.client(user.localpart(), user.password());
        other.userDataManagement().whoAmI();

        user.client().logoutAllDevices();

        UserDataManagement revoked = other.userDataManagement();
        assertThatExceptionOfType(MatrixException.class).isThrownBy(revoked::whoAmI)
                .extracting(MatrixException::getCode).isEqualTo("M_UNKNOWN_TOKEN");
    }

    @Test
    void changesThePassword(Homeserver server) {
        TestUser user = loggedIn(server);
        String changed = Homeserver.unique("changed");

        AdditionalAuthenticationRequiredMatrixException challenge = catchThrowableOfType(
                AdditionalAuthenticationRequiredMatrixException.class,
                () -> user.client().userManagement().changePassword(null, false, changed));
        user.client().userManagement().changePassword(password(user, challenge.session()), false, changed);

        assertThat(server.client(user.localpart(), changed).userDataManagement().whoAmI().userId())
                .isEqualTo(user.userId());
        UserDataManagement previous = server.client(user.localpart(), user.password()).userDataManagement();
        assertThatExceptionOfType(MatrixException.class).isThrownBy(previous::whoAmI);
    }

    @Test
    void deactivatesTheAccount(Homeserver server) {
        TestUser user = loggedIn(server);

        AdditionalAuthenticationRequiredMatrixException challenge = catchThrowableOfType(
                AdditionalAuthenticationRequiredMatrixException.class,
                () -> user.client().userManagement().deactivateAccount(false, null));
        String unbind = user.client().userManagement().deactivateAccount(password(user, challenge.session()), false,
                null);

        assertThat(unbind).isNotBlank();
        UserDataManagement previous = server.client(user.localpart(), user.password()).userDataManagement();
        assertThatExceptionOfType(MatrixException.class).isThrownBy(previous::whoAmI);
    }

    @Test
    void issuesAnOpenIdToken(Homeserver server) {
        TestUser user = loggedIn(server);

        OpenIdTokenResponse token = user.client().userManagement().requestOpenIdToken(user.userId());

        assertThat(token.accessToken()).isNotBlank();
        assertThat(token.matrixServerName()).isEqualTo(server.serverName());
    }

    @Test
    void managesThirdPartyIdentifiers(Homeserver server) {
        TestUser user = loggedIn(server);
        String address = Homeserver.unique("nobody") + "@example.org";

        assertThat(user.client().accountManagement().getThirdPartyIdentifiers()).isEmpty();
        assertThat(user.client().accountManagement()
                .unbindThirdPartyIdentifier(new Unbind3pidRequest(address, null, ThirdPartyMedium.EMAIL))).isNotNull();
        assertThat(user.client().accountManagement()
                .deleteThirdPartyIdentifier(new Delete3pidRequest(address, null, ThirdPartyMedium.EMAIL))).isNotNull();
    }

    @Test
    void tellsAUserAboutTheirOwnSessions(Homeserver server) {
        TestUser user = loggedIn(server);

        assertThat(user.client().serverAdminManagement().getWhoIs(user.userId()).userId()).isEqualTo(user.userId());
    }

    private static TestUser loggedIn(Homeserver server) {
        TestUser user = server.register();
        user.client().userDataManagement().whoAmI();
        return user;
    }

    private static AuthenticationData password(TestUser user, String session) {
        return new AuthenticationData("m.login.password", session, Map.of("identifier",
                Map.of("type", "m.id.user", "user", user.localpart()), "password", user.password()));
    }

    /** Sends one request with an access token which the server does not know, as if it had expired. */
    private static final class SpoiledToken implements Transport {
        private final Transport delegate = new JdkHttpTransport();
        private final AtomicBoolean spoil = new AtomicBoolean();
        private volatile boolean refused;

        @Override
        public Response execute(Request request) {
            if (!request.headers().containsKey("Authorization") || !spoil.compareAndSet(true, false)) {
                return delegate.execute(request);
            }
            Map<String, String> headers = new HashMap<>(request.headers());
            headers.put("Authorization", "Bearer expired");
            URI url = request.url();
            Response response = delegate
                    .execute(new Request(request.method(), url, headers, request.body(), request.binaryBody()));
            refused = response.statusCode() == 401;
            return response;
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            return delegate.executeAsync(request);
        }
    }
}
