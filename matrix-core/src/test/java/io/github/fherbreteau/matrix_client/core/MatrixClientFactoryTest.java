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
import io.github.fherbreteau.matrix_client.core.util.CountingTransport;
import io.github.fherbreteau.matrix_client.core.util.CustomizedClassLoader;
import io.github.fherbreteau.matrix_client.core.util.DiscoveryJsonCodec;
import io.github.fherbreteau.matrix_client.core.util.DummyJsonCodec;
import io.github.fherbreteau.matrix_client.core.util.DummyTransport;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;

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
        MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.org").jsonCodex(new DummyJsonCodec());
        assertThatIllegalStateException().isThrownBy(factory::build)
                .withMessage("No Http Transport found! At least one http transport must be available in classpath");
    }

    @Test
    void shouldRequireAMatrixAuthenticationProviderWhenCreatingTheMatrixClient() {
        MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.org").jsonCodex(new DummyJsonCodec())
                .transport(new DummyTransport());
        assertThatIllegalStateException().isThrownBy(factory::build)
                .withMessage("MatrixAuthenticatorProvider is required");
    }

    @Test
    void shouldCreateTheMatrixClient() {
        MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.org").jsonCodex(new DummyJsonCodec())
                .transport(new DummyTransport()).withAccessToken("@user:domain.com", "accessToken");

        assertThatCode(factory::build).doesNotThrowAnyException();

    }

    @Test
    void validatesUriSyntaxAndScheme() {
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> MatrixClientFactory.factory((String) null));
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> MatrixClientFactory.factory("  "));
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> MatrixClientFactory.factory("not a valid URI"));
        URI file = URI.create("file:///tmp/matrix");
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> MatrixClientFactory.factory(file));
        URI noScheme = URI.create("//matrix.example/path");
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> MatrixClientFactory.factory(noScheme));
    }

    @Test
    void configuresViaAliasesAndCreatesClientsWithBothAuthenticationModes() {
        JsonCodec codec = new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return null;
            }

            @Override
            public <T> T deserialize(String json, TypeRef<T> type) {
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
        JsonCodec discoveryCodec = new DiscoveryJsonCodec();

        MatrixClientImpl fixedTokenClient = (MatrixClientImpl) MatrixClientFactory.factory("https://matrix.example")
                .jsonCodec(codec).transport(transport).discover(false).withAccessToken("@alice:example.org", "token")
                .build();
        MatrixClientImpl passwordClient = (MatrixClientImpl) MatrixClientFactory
                .factory(URI.create("http://matrix.example")).jsonCodex(discoveryCodec).transport(transport)
                .discover(true).withUsernamePassword("alice", "password").build();

        assertThat(fixedTokenClient.baseUri()).isEqualTo(URI.create("https://matrix.example"));
        assertThat(passwordClient.baseUri()).isEqualTo(URI.create("http://matrix.example"));
    }

    @Test
    void rejectsBuildWhenAuthenticatorIsResetAndAllowsProviderInjection() {
        JsonCodec codec = new DummyJsonCodec();
        Transport transport = new DummyTransport();
        MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.example").jsonCodec(codec)
                .transport(transport).withAccessToken("@alice:example.org", "token").authenticator(null);

        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(factory::build)
                .withMessage("MatrixAuthenticatorProvider is required");

        assertThat(factory.withUsernamePassword("alice", "password", true).build()).isInstanceOf(MatrixClient.class);
    }

    @Test
    void shouldCloseTheCreatedTransportWhenNoAuthenticatorIsProvided() {
        ClassLoader previousClassLoader = Thread.currentThread().getContextClassLoader();
        try {
            CustomizedClassLoader classLoader = new CustomizedClassLoader();
            Thread.currentThread().setContextClassLoader(classLoader);
            classLoader.registerServiceImplementations(Transport.class, CountingTransport.class);
            classLoader.registerServiceImplementations(JsonCodec.class, DummyJsonCodec.class);

            MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.example");

            assertThatExceptionOfType(IllegalStateException.class).isThrownBy(factory::build)
                    .withMessage("MatrixAuthenticatorProvider is required");

            assertThat(CountingTransport.getCloseCount()).isEqualTo(1);
        } finally {
            Thread.currentThread().setContextClassLoader(previousClassLoader);
        }
    }

    @Test
    void shouldThrowIllegalStateExceptionWhenMultipleImplementationsOfTransportAreFound() {
        ClassLoader previousClassLoader = Thread.currentThread().getContextClassLoader();
        try {
            CustomizedClassLoader classLoader = new CustomizedClassLoader();
            Thread.currentThread().setContextClassLoader(classLoader);
            classLoader.registerServiceImplementations(Transport.class, CountingTransport.class, DummyTransport.class);
            classLoader.registerServiceImplementations(JsonCodec.class, DummyJsonCodec.class);

            MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.example")
                    .withAccessToken("@alice:example.org", "token");

            assertThatExceptionOfType(IllegalStateException.class).isThrownBy(factory::build).withMessageContaining(
                    "Too many Http Transport found! use transport(HttpTransport transport) to specify implementation to use");
        } finally {
            Thread.currentThread().setContextClassLoader(previousClassLoader);
        }
    }

    @Test
    void shouldThrowIllegalStateExceptionWhenMultipleImplementationsOfJsonCodecAreFound() {
        ClassLoader previousClassLoader = Thread.currentThread().getContextClassLoader();
        try {
            CustomizedClassLoader classLoader = new CustomizedClassLoader();
            Thread.currentThread().setContextClassLoader(classLoader);
            classLoader.registerServiceImplementations(Transport.class, CountingTransport.class);
            classLoader.registerServiceImplementations(JsonCodec.class, DummyJsonCodec.class, DiscoveryJsonCodec.class);

            MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.example")
                    .withAccessToken("@alice:example.org", "token");

            assertThatExceptionOfType(IllegalStateException.class).isThrownBy(factory::build).withMessageContaining(
                    "Too many Json Codec found! use jsonCodec(JsonCodec codec) to specify implementation to use");
        } finally {
            Thread.currentThread().setContextClassLoader(previousClassLoader);
        }
    }
}