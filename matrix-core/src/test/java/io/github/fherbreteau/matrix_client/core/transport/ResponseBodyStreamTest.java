package io.github.fherbreteau.matrix_client.core.transport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.io.ByteArrayInputStream;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class ResponseBodyStreamTest {

    private final AtomicInteger aborts = new AtomicInteger();
    private final AtomicInteger closes = new AtomicInteger();

    private ResponseBodyStream stream(Closeable response) {
        return new ResponseBodyStream(new ByteArrayInputStream(new byte[] { 1, 2 }), response, aborts::incrementAndGet);
    }

    @Test
    void doesNotAbortABodyReadToItsEnd() throws IOException {
        try (ResponseBodyStream body = stream(closes::incrementAndGet)) {
            assertThat(body.readAllBytes()).containsExactly(1, 2);
        }

        assertThat(aborts).hasValue(0);
        assertThat(closes).hasValue(1);
    }

    @Test
    void abortsOnceWhenClosedEarly() throws IOException {
        ResponseBodyStream body = stream(closes::incrementAndGet);
        assertThat(body.read()).isEqualTo(1);

        body.close();
        body.close();

        assertThat(aborts).hasValue(1);
        assertThat(closes).hasValue(1);
    }

    @Test
    void ignoresCloseFailuresOnlyAfterAnAbort() throws IOException {
        Closeable failing = () -> {
            throw new IOException("closed");
        };
        stream(failing).close();

        ResponseBodyStream complete = stream(failing);
        assertThat(complete.read(new byte[2])).isEqualTo(2);
        assertThat(complete.read()).isEqualTo(-1);
        assertThatExceptionOfType(IOException.class).isThrownBy(complete::close);
        assertThat(aborts).hasValue(1);
    }

    @Test
    void returnsFromAZeroLengthReadWithoutReadingTheSource() throws IOException {
        InputStream blocking = new InputStream() {
            @Override
            public int read() {
                throw new AssertionError("The source must not be read");
            }
        };
        try (ResponseBodyStream body = new ResponseBodyStream(blocking, closes::incrementAndGet,
                aborts::incrementAndGet)) {
            assertThat(body.read(new byte[1], 1, 0)).isZero();
        }
    }
}
