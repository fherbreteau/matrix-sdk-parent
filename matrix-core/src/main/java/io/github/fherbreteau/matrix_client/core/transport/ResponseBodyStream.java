package io.github.fherbreteau.matrix_client.core.transport;

import java.io.Closeable;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

/**
 * Body of a {@link StreamingResponse}, for {@link Transport} implementations whose client library needs the request to
 * be aborted to abandon a transfer.
 *
 * <p>
 * Closing the stream before its end was read runs the abort action, then closes the response, ignoring the
 * {@link IOException} an aborted connection is expected to raise. A zero-length read returns immediately, as some
 * client streams would otherwise block until more data arrives.
 *
 * <p>
 * This SDK transport type has no direct Matrix specification counterpart.
 */
public final class ResponseBodyStream extends FilterInputStream {

    private final Closeable response;
    private final Runnable abort;
    private boolean complete;
    private boolean closed;

    /**
     * Creates a response body stream.
     *
     * @param body     body stream of the client library
     * @param response resource to close with the stream
     * @param abort    action abandoning the transfer, run only if the body was not read to its end
     * @throws NullPointerException if an argument is {@code null}
     */
    public ResponseBodyStream(InputStream body, Closeable response, Runnable abort) {
        super(Objects.requireNonNull(body, "body"));
        this.response = Objects.requireNonNull(response, "response");
        this.abort = Objects.requireNonNull(abort, "abort");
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
