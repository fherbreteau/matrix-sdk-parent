package io.github.fherbreteau.matrix_client.http.apache5;

import java.io.Closeable;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

/**
 * Streamed response body. Closing it before its end aborts the request instead of draining the rest of the body.
 */
final class ResponseStream extends FilterInputStream {

    private final Closeable response;
    private final Runnable abort;
    private boolean complete;
    private boolean closed;

    ResponseStream(InputStream in, Closeable response, Runnable abort) {
        super(in);
        this.response = response;
        this.abort = abort;
    }

    @Override
    public int read() throws IOException {
        int value = super.read();
        complete |= value < 0;
        return value;
    }

    @Override
    public int read(byte[] buffer, int offset, int length) throws IOException {
        if (length == 0) {
            // Some client streams block until more data arrives
            Objects.checkFromIndexSize(offset, length, buffer.length);
            return 0;
        }
        int read = super.read(buffer, offset, length);
        complete |= read < 0;
        return read;
    }

    @Override
    public void close() throws IOException {
        if (closed) {
            return;
        }
        closed = true;
        if (!complete) {
            abort.run();
        }
        try (response) {
            super.close();
        } catch (IOException e) {
            // Closing an aborted connection is expected to fail
            if (complete) {
                throw e;
            }
        }
    }
}
