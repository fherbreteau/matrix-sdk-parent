package io.github.fherbreteau.matrix_client.core.transport;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class HttpResponseTest {

    @Test
    void getsHeaderWithoutCaseSensitivity() {
        HttpResponse response = new HttpResponse(200, Map.of("Retry-After", "2"), "");

        assertThat(response.getHeader("retry-after")).isEqualTo("2");
    }

    @Test
    void defensivelyCopiesBinaryBody() {
        byte[] bytes = { 1, 2, 3 };
        HttpResponse response = new HttpResponse(200, Map.of(), null, bytes);
        bytes[0] = 9;

        assertThat(response.binaryBody()).containsExactly(1, 2, 3);
        byte[] returned = response.binaryBody();
        returned[1] = 9;
        assertThat(response.binaryBody()).containsExactly(1, 2, 3);
    }
}
