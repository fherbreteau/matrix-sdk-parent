package io.github.fherbreteau.matrix_client.core.internal;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.ResponseBodies;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;

/**
 * Reads the small bodies, errors and JSON answers, of responses to streaming requests.
 */
public final class StreamedBodies {

    // Blocking reads must not use the threads of the transport, which may be needed to deliver the body.
    private static final Executor READERS = task -> Thread.ofVirtual().start(task);

    private static final int MAX_BYTES = 1 << 20;

    private StreamedBodies() {
    }

    /**
     * Reads the body into a buffered response and closes the streaming one.
     */
    public static Response buffer(StreamingResponse response) {
        byte[] bytes = read(response);
        return new Response(response.statusCode(), response.headers(),
                ResponseBodies.text(response.getHeader("Content-Type"), bytes), bytes);
    }

    /**
     * Runs a blocking read on a new virtual thread. Unlike {@link CompletableFuture#supplyAsync}, cancelling the
     * returned future never skips the task, which has a response to close.
     */
    public static <T> CompletableFuture<T> readAsync(Supplier<T> task) {
        return readAsync(task, READERS);
    }

    static <T> CompletableFuture<T> readAsync(Supplier<T> task, Executor executor) {
        CompletableFuture<T> result = new CompletableFuture<>();
        executor.execute(() -> {
            try {
                result.complete(task.get());
            } catch (RuntimeException | Error e) {
                result.completeExceptionally(e);
            }
        });
        return result;
    }

    /**
     * Gives back a response whose body was already read, so that it can be read again.
     */
    public static StreamingResponse replay(Response response) {
        byte[] bytes = response.binaryBody();
        return new StreamingResponse(response.statusCode(), response.headers(),
                new ByteArrayInputStream(bytes == null ? new byte[0] : bytes));
    }

    private static byte[] read(StreamingResponse response) {
        try (response) {
            return response.body().readNBytes(MAX_BYTES);
        } catch (IOException e) {
            throw new TransportMatrixException("Could not read the response body", e);
        }
    }
}
