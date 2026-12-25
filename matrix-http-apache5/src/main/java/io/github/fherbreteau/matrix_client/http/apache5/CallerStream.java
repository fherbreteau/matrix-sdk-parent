package io.github.fherbreteau.matrix_client.http.apache5;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Request body stream owned by the caller: closing it does nothing, and it fails if it ends before the declared length.
 */
final class CallerStream extends FilterInputStream {

    private long remaining;

    CallerStream(InputStream in, long contentLength) {
        super(in);
        this.remaining = contentLength;
    }

    @Override
    public int read() throws IOException {
        int value = super.read();
        count(value < 0 ? -1 : 1);
        return value;
    }

    @Override
    public int read(byte[] buffer, int offset, int length) throws IOException {
        int read = super.read(buffer, offset, length);
        count(read);
        return read;
    }

    @Override
    public void close() {
        // Closed by the caller
    }

    private void count(int read) throws IOException {
        if (read > 0) {
            remaining -= read;
        } else if (read < 0 && remaining > 0) {
            throw new IOException("Request body ended before its declared content length");
        }
    }
}
