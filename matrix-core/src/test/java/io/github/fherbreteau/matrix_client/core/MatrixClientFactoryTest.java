package io.github.fherbreteau.matrix_client.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.internal.MatrixClientImpl;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

class MatrixClientFactoryTest {

    @Test
    void shouldCreateAClientFactoryWhenURIisValid() {
        assertThatCode(() -> MatrixClientFactory.factory("https://matrix.org")).doesNotThrowAnyException();

    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenURIisNullString() {
        assertThatCode(() -> MatrixClientFactory.factory((String) null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("baseUrl is required");
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenURIisNullURI() {
        assertThatCode(() -> MatrixClientFactory.factory((URI) null)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("baseUrl is required");
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenURIisEmpty() {
        assertThatCode(() -> MatrixClientFactory.factory("")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("baseUrl is required");
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenURIisBlank() {
        assertThatCode(() -> MatrixClientFactory.factory(" ")).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("baseUrl is required");
    }

    @Test
    void shouldThrowIllegalArgumentExceptionWhenURIHasUnsupportedScheme() {
        assertThatCode(() -> MatrixClientFactory.factory("ftp://domain.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unsupported Scheme. Only http or https are supported");
    }

    @Test
    void shouldRequireAJsonCodecWhenCreatingTheMatrixClient() {
        MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.org");
        assertThatIllegalStateException().isThrownBy(factory::build)
                .withMessage("No Json Codec found! At least one json codec must be available in classpath");
    }

    @Test
    void shouldRequireATransportWhenCreatingTheMatrixClient() {
        MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.org").jsonCodex(new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return null;
            }

            @Override
            public <T> T deserialize(String json, io.github.fherbreteau.matrix_client.core.codec.TypeRef<T> type) {
                return null;
            }

            @Override
            public <T> String serialize(T value) {
                return null;
            }
        });
        assertThatIllegalStateException().isThrownBy(factory::build)
                .withMessage("No Http Transport found! At least one http transport must be available in classpath");
    }

    @Test
    void shouldRequireAMatrixAuthenticationProviderWhenCreatingTheMatrixClient() {
        MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.org").jsonCodex(new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return null;
            }

            @Override
            public <T> T deserialize(String json, io.github.fherbreteau.matrix_client.core.codec.TypeRef<T> type) {
                return null;
            }

            @Override
            public <T> String serialize(T value) {
                return null;
            }
        }).transport(new Transport() {
            @Override
            public Response execute(Request request) throws MatrixException {
                return new Response(200, Map.of(), "{}");
            }

            @Override
            public CompletableFuture<Response> executeAsync(Request request) {
                Response response = new Response(200, Map.of(), "{}");
                return CompletableFuture.completedFuture(response);
            }
        });
        assertThatIllegalStateException().isThrownBy(factory::build)
                .withMessage("MatrixAuthenticatorProvider is required");
    }

    @Test
    void shouldCreateTheMatrixClient() {
        MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.org").jsonCodex(new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return null;
            }

            @Override
            public <T> T deserialize(String json, io.github.fherbreteau.matrix_client.core.codec.TypeRef<T> type) {
                return null;
            }

            @Override
            public <T> String serialize(T value) {
                return null;
            }
        }).transport(new Transport() {
            @Override
            public Response execute(Request request) throws MatrixException {
                return new Response(200, Map.of(), "{}");
            }

            @Override
            public CompletableFuture<Response> executeAsync(Request request) {
                Response response = new Response(200, Map.of(), "{}");
                return CompletableFuture.completedFuture(response);
            }
        }).withAccessToken("@user:domain.com", "accessToken");

        assertThatCode(factory::build).doesNotThrowAnyException();

    }

    @Test
    void validatesUriSyntaxAndScheme() {
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> MatrixClientFactory.factory((String) null));
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> MatrixClientFactory.factory("  "));
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> MatrixClientFactory.factory("not a valid URI"));
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> MatrixClientFactory.factory(URI.create("file:///tmp/matrix")));
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> MatrixClientFactory.factory(URI.create("//matrix.example/path")));
    }

    @Test
    void configuresViaAliasesAndCreatesClientsWithBothAuthenticationModes() {
        JsonCodec codec = new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return null;
            }

            @Override
            public <T> T deserialize(String json, io.github.fherbreteau.matrix_client.core.codec.TypeRef<T> type) {
                return null;
            }

            @Override
            public <T> String serialize(T value) {
                return "{}";
            }
        };
        Transport transport = new Transport() {
            @Override
            public Response execute(Request request) throws MatrixException {
                String body = request.url().getPath().endsWith(".well-known/matrix/client") ? "discovery" : "{}";
                return new Response(200, Map.of(), body);
            }

            @Override
            public CompletableFuture<Response> executeAsync(Request request) {
                return CompletableFuture.completedFuture(execute(request));
            }
        };
        JsonCodec discoveryCodec = new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                if ("discovery".equals(json)) {
                    return type.cast(new io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation(
                            new io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation.HomeServerInfo(
                                    URI.create("http://matrix.example")),
                            null, Map.of()));
                }
                return null;
            }

            @Override
            public <T> T deserialize(String json, io.github.fherbreteau.matrix_client.core.codec.TypeRef<T> type) {
                return null;
            }

            @Override
            public <T> String serialize(T value) {
                return "{}";
            }
        };

        MatrixClientImpl fixedTokenClient = (MatrixClientImpl) MatrixClientFactory.factory("https://matrix.example")
                .jsonCodec(codec).jsonCodex(null).jsonCodec(codec).transport(transport).discover(false)
                .withAccessToken("@alice:example.org", "token").build();
        MatrixClientImpl passwordClient = (MatrixClientImpl) MatrixClientFactory
                .factory(URI.create("http://matrix.example")).jsonCodex(discoveryCodec).transport(transport)
                .discover(true).withUsernamePassword("alice", "password").build();

        assertThat(fixedTokenClient.baseUri()).isEqualTo(URI.create("https://matrix.example"));
        assertThat(passwordClient.baseUri()).isEqualTo(URI.create("http://matrix.example"));
    }

    @Test
    void rejectsBuildWhenAuthenticatorIsResetAndAllowsProviderInjection() {
        JsonCodec codec = new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return null;
            }

            @Override
            public <T> T deserialize(String json, io.github.fherbreteau.matrix_client.core.codec.TypeRef<T> type) {
                return null;
            }

            @Override
            public <T> String serialize(T value) {
                return "{}";
            }
        };
        Transport transport = new Transport() {
            @Override
            public Response execute(Request request) {
                return new Response(200, Map.of(), "{}");
            }

            @Override
            public CompletableFuture<Response> executeAsync(Request request) {
                return CompletableFuture.completedFuture(new Response(200, Map.of(), "{}"));
            }
        };
        MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.example").jsonCodec(codec)
                .transport(transport).withAccessToken("@alice:example.org", "token").authenticator(null);

        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(factory::build)
                .withMessage("MatrixAuthenticatorProvider is required");

        assertThat(factory.withUsernamePassword("alice", "password", true).build()).isInstanceOf(MatrixClient.class);
    }
}