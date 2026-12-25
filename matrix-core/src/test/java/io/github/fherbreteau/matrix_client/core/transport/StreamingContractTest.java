package io.github.fherbreteau.matrix_client.core.transport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.TransportTester;

class StreamingContractTest {

    private static final URI URL = URI.create("https://example.org/");

    @Test
    void legacyTransportsDoNotSupportStreaming() {
        StreamingRequest request = new StreamingRequest(Method.GET, URL, null, null, -1);
        try (Transport legacy = new TransportTester()) {
            assertThat(legacy.supportsStreaming()).isFalse();
            assertThatExceptionOfType(UnsupportedOperationException.class)
                    .isThrownBy(() -> legacy.executeStreaming(request));
            assertThatExceptionOfType(UnsupportedOperationException.class)
                    .isThrownBy(() -> legacy.executeStreamingAsync(request));
        }
    }

    @Test
    void validatesStreamingValues() {
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> new StreamingRequest(Method.GET, URL, Map.of(), null, -2));
        try (StreamingResponse response = new StreamingResponse(200, Map.of("Content-Type", "a/b"),
                new ByteArrayInputStream(new byte[0]))) {
            assertThat(response.getHeader("content-type")).isEqualTo("a/b");
            assertThat(response.getHeader(null)).isNull();
        }
    }

    @Test
    void representsBodyPresenceFromTheStatus() {
        assertThat(ResponseBodies.binary(204, new byte[0])).isNull();
        assertThat(ResponseBodies.binary(304, null)).isNull();
        assertThat(ResponseBodies.binary(200, null)).isEmpty();
        assertThat(ResponseBodies.text("text/plain", new byte[0])).isNull();
        assertThat(ResponseBodies.text("text/plain", null)).isNull();
    }

    @Test
    void appliesTheCharsetPolicy() {
        byte[] latin = "é".getBytes(StandardCharsets.ISO_8859_1);
        byte[] utf = "é".getBytes(StandardCharsets.UTF_8);

        assertThat(ResponseBodies.text("text/plain; charset=\"ISO-8859-1\"", latin)).isEqualTo("é");
        assertThat(ResponseBodies.text("application/json; charset=ISO-8859-1", utf)).isEqualTo("é");
        assertThat(ResponseBodies.text("text/plain; charset=unknown-x", utf)).isEqualTo("é");
        assertThat(ResponseBodies.text("text/plain", utf)).isEqualTo("é");
        assertThat(ResponseBodies.text(null, utf)).isEqualTo("é");
        assertThat(ResponseBodies.text(null, latin)).isNull();
        assertThat(ResponseBodies.text("image/png", utf)).isNull();
    }
}
