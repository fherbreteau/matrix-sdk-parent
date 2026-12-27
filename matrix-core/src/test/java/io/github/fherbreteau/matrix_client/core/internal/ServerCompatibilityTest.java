package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.JsonCodecTester;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthenticationProvider;
import io.github.fherbreteau.matrix_client.core.auth.Refreshable;
import io.github.fherbreteau.matrix_client.core.exception.UnsupportedServerMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.RefreshRequest;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;
import io.github.fherbreteau.matrix_client.model.auth.RefreshResponse;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;

class ServerCompatibilityTest {

    private static final URI BASE = URI.create("https://matrix.example");

    private final JsonCodecTester codec = new JsonCodecTester();
    private final ServerStub server = new ServerStub();

    @Test
    void refusesAServerBelowTheMinimumVersion() {
        codec.registerDeserialization("old", new VersionsResponse(Map.of(), List.of("r0.6.1", "v1.9")));
        server.anonymousVersions = "old";
        MatrixAuthenticationProvider provider = MatrixAuthenticationProvider.withFixedToken("@alice:example.org",
                "token");

        assertThatExceptionOfType(UnsupportedServerMatrixException.class)
                .isThrownBy(() -> new MatrixClientImpl(BASE, false, codec, server, provider))
                .withMessageContaining("r0.6.1, v1.9");
    }

    @Test
    void readsVersionsAgainAfterLoginButNotAfterRefresh() {
        VersionsResponse anonymous = new VersionsResponse(Map.of(), List.of("v1.10"));
        VersionsResponse authenticated = new VersionsResponse(Map.of("org.example.flag", true), List.of("v1.11"));
        registerSession(anonymous, authenticated);
        MatrixAuthenticationProvider provider = MatrixAuthenticationProvider.withUsernamePassword("alice", "password",
                true);
        List<Object> authentication = new ArrayList<>();
        MatrixClientImpl client = new MatrixClientImpl(BASE, false, codec, server, (uri, c, t) -> {
            var created = provider.create(uri, c, t);
            authentication.add(created);
            return created;
        });
        assertThat(client.serverVersions()).isEqualTo(anonymous);
        assertThat(server.requests).containsExactly("versions anonymous");

        ((MatrixAuthentication) authentication.getFirst()).buildAuthenticationHeaders(true);

        assertThat(client.serverVersions()).isEqualTo(authenticated);
        assertThat(server.requests).containsExactly("versions anonymous", "login", "versions Bearer access");

        ((Refreshable) authentication.getFirst()).refresh();

        assertThat(server.requests).containsExactly("versions anonymous", "login", "versions Bearer access", "refresh");
    }

    @Test
    void keepsTheKnownVersionsWhenTheyCannotBeReadAfterLogin() {
        VersionsResponse anonymous = new VersionsResponse(Map.of(), List.of("v1.10"));
        registerSession(anonymous, null);
        server.authenticatedStatus = 500;
        List<MatrixAuthentication> authentication = new ArrayList<>();
        MatrixAuthenticationProvider provider = MatrixAuthenticationProvider.withUsernamePassword("alice", "password",
                false);
        MatrixClientImpl client = new MatrixClientImpl(BASE, false, codec, server, (uri, c, t) -> {
            var created = provider.create(uri, c, t);
            authentication.add(created);
            return created;
        });

        assertThat(authentication.getFirst().buildAuthenticationHeaders(true)).containsKey("Authorization");
        assertThat(client.serverVersions()).isEqualTo(anonymous);
    }

    private void registerSession(VersionsResponse anonymous, VersionsResponse authenticated) {
        codec.registerSerialization(LoginRequest.class, "login-request");
        codec.registerSerialization(RefreshRequest.class, "refresh-request");
        codec.registerDeserialization("anonymous", anonymous);
        codec.registerDeserialization("authenticated", authenticated);
        codec.registerDeserialization("session", new LoginResponse("access", UserId.of("@alice:example.org"), "refresh",
                null, DeviceId.of("DEVICE"), null, null));
        codec.registerDeserialization("refreshed", new RefreshResponse("access2", null, "refresh2"));
    }

    private static final class ServerStub implements Transport {

        private final List<String> requests = new ArrayList<>();
        private String anonymousVersions = "anonymous";
        private int authenticatedStatus = 200;

        @Override
        public Response execute(Request request) {
            String path = request.url().getPath();
            String name = path.substring(path.lastIndexOf('/') + 1);
            if (name.equals("versions")) {
                String authorization = request.headers() == null ? null : request.headers().get("Authorization");
                requests.add("versions " + (authorization == null ? "anonymous" : authorization));
                return authorization == null ? new Response(200, Map.of(), anonymousVersions)
                        : new Response(authenticatedStatus, Map.of(), "authenticated");
            }
            requests.add(name);
            return new Response(200, Map.of(), name.equals("login") ? "session" : "refreshed");
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            return CompletableFuture.completedFuture(execute(request));
        }
    }
}
