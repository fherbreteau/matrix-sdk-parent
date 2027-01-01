package io.github.fherbreteau.matrix_client.test.homeserver;

import java.net.URI;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

/** Records the method and path of every request, and otherwise behaves as the transport it wraps. */
final class RecordingTransport implements Transport {

    /** A sent request. */
    record Sent(Method method, String rawPath) {
    }

    /** The requests sent by all the transports of a test class. */
    static final class Recorder {
        private final List<Sent> requests = new CopyOnWriteArrayList<>();

        List<Sent> requests() {
            return List.copyOf(requests);
        }

        private void add(Method method, URI url) {
            requests.add(new Sent(method, url.getRawPath()));
        }
    }

    private final Transport delegate;
    private final Recorder recorder;

    RecordingTransport(Transport delegate, Recorder recorder) {
        this.delegate = delegate;
        this.recorder = recorder;
    }

    @Override
    public Response execute(Request request) {
        recorder.add(request.method(), request.url());
        return delegate.execute(request);
    }

    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        recorder.add(request.method(), request.url());
        return delegate.executeAsync(request);
    }

    @Override
    public boolean supportsStreaming() {
        return delegate.supportsStreaming();
    }

    @Override
    public StreamingResponse executeStreaming(StreamingRequest request) {
        recorder.add(request.method(), request.url());
        return delegate.executeStreaming(request);
    }

    @Override
    public CompletableFuture<StreamingResponse> executeStreamingAsync(StreamingRequest request) {
        recorder.add(request.method(), request.url());
        return delegate.executeStreamingAsync(request);
    }

    @Override
    public void close() {
        try {
            delegate.close();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Unable to close the transport", e);
        }
    }
}
