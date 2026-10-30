package io.github.fherbreteau.matrix_client.core;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.net.URI;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.transport.HttpRequest;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;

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
        assertThatIllegalStateException().isThrownBy(() -> factory.build())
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
            public <T> String serialize(T value) {
                return null;
            }
        });
        assertThatIllegalStateException().isThrownBy(() -> factory.build())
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
            public <T> String serialize(T value) {
                return null;
            }
        }).transport(new HttpTransport() {
            @Override
            public HttpResponse execute(HttpRequest request) throws MatrixException {
                return new HttpResponse(200, Map.of(), "{}");
            }
        });
        assertThatIllegalStateException().isThrownBy(() -> factory.build())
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
            public <T> String serialize(T value) {
                return null;
            }
        }).transport(new HttpTransport() {
            @Override
            public HttpResponse execute(HttpRequest request) throws MatrixException {
                return new HttpResponse(200, Map.of(), "{}");
            }
        }).withAccessToken("accessToken");

        assertThatCode(() -> factory.build()).doesNotThrowAnyException();

    }
}