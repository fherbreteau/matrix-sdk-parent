package io.github.fherbreteau.matrix_client.http.apache5;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import org.junit.jupiter.api.Test;

class CallerStreamTest {

    @Test
    void failsWhenTheStreamEndsBeforeItsDeclaredLength() throws IOException {
        try (CallerStream stream = new CallerStream(new ByteArrayInputStream(new byte[1]), 2)) {
            assertThat(stream.read()).isZero();
            assertThatExceptionOfType(IOException.class).isThrownBy(stream::read);
        }
    }

    @Test
    void acceptsAnUnknownLength() throws IOException {
        try (CallerStream stream = new CallerStream(new ByteArrayInputStream(new byte[0]), -1)) {
            assertThat(stream.read()).isEqualTo(-1);
        }
    }
}
