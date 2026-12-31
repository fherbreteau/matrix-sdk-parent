package io.github.fherbreteau.matrix_client.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.auth.SsoAction;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;

class SsoAndTokenLoginTest {

    private static final URI BASE = URI.create("https://matrix.example/base");

    @Test
    void buildsTheRedirectAddressWithoutSendingAnything() {
        MatrixClientFactory factory = MatrixClientFactory.factory(BASE);
        URI callback = URI.create("com.example.app:/callback?id=a&b=c");

        assertThat(factory.ssoRedirectUri(callback, null))
                .hasToString("https://matrix.example/base/_matrix/client/v3/login/sso/redirect"
                        + "?redirectUrl=com.example.app%3A%2Fcallback%3Fid%3Da%26b%3Dc&action=login");
        assertThat(factory.ssoRedirectUri(callback, "oidc/a b", SsoAction.REGISTER).toString())
                .startsWith("https://matrix.example/base/_matrix/client/v3/login/sso/redirect/oidc%2Fa%20b?")
                .endsWith("&action=register");
    }

    @Test
    void exchangesTheLoginTokenWhenTheClientIsBuilt() throws Exception {
        JsonCodecTester codec = new JsonCodecTester();
        codec.registerSerialization(LoginRequest.class, "token-login");
        codec.registerDeserialization("session", new LoginResponse("access", UserId.of("@alice:example.org"), null,
                Duration.ZERO, DeviceId.of("DEVICE"), null, null));
        List<Request> requests = new ArrayList<>();
        Transport transport = new Transport() {
            @Override
            public Response execute(Request request) {
                requests.add(request);
                String body = request.url().getPath().endsWith("/login") ? "session"
                        : JsonCodecTester.SUPPORTED_VERSIONS;
                return new Response(200, Map.of(), body);
            }

            @Override
            public CompletableFuture<Response> executeAsync(Request request) {
                return CompletableFuture.completedFuture(execute(request));
            }
        };

        try (MatrixClient client = MatrixClientFactory.factory(BASE).jsonCodec(codec).transport(transport)
                .withLoginToken("token").build()) {
            assertThat(client).isNotNull();
            assertThat(requests).filteredOn(request -> request.url().getPath().endsWith("/_matrix/client/v3/login"))
                    .singleElement().extracting(Request::body).isEqualTo("token-login");
        }
    }

    @Test
    void rejectsAnAuthenticatorForOAuth() {
        MatrixClientFactory factory = MatrixClientFactory.factory(BASE).withLoginToken("token");

        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(factory::oauth2Login);
    }
}
