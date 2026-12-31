package io.github.fherbreteau.matrix_client.core.internal;

import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

/**
 * Streaming transport answering queued responses, which reads the request bodies as a real transport does.
 */
final class StreamingTransportTester implements Transport {

    final List<StreamingRequest> requests = new ArrayList<>();
    final List<String> sentBodies = new ArrayList<>();
    final List<Body> responseBodies = new ArrayList<>();
    final Queue<StreamingResponse> responses = new ArrayDeque<>();
    final List<Request> bufferedRequests = new ArrayList<>();
    Function<Request, Response> buffered = request -> new Response(200, Map.of(), "ok");

    Body answer(int status, String content) {
        Body body = new Body(content);
        responseBodies.add(body);
        responses.add(new StreamingResponse(status, Map.of("content-type", "application/json"), body));
        return body;
    }

    @Override
    public Response execute(Request request) {
        bufferedRequests.add(request);
        return buffered.apply(request);
    }

    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        return CompletableFuture.completedFuture(execute(request));
    }

    @Override
    public boolean supportsStreaming() {
        return true;
    }

    @Override
    public StreamingResponse executeStreaming(StreamingRequest request) {
        requests.add(request);
        if (request.body() != null) {
            try {
                sentBodies.add(new String(request.body().readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return responses.remove();
    }

    @Override
    public CompletableFuture<StreamingResponse> executeStreamingAsync(StreamingRequest request) {
        return CompletableFuture.completedFuture(executeStreaming(request));
    }

    static final class Body extends FilterInputStream {
        boolean closed;

        Body(String content) {
            this(new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)));
        }

        private Body(InputStream content) {
            super(content);
        }

        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }
    }
}
