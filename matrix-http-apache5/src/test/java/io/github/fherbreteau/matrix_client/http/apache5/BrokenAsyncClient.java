package io.github.fherbreteau.matrix_client.http.apache5;

import java.io.IOException;
import java.util.concurrent.Future;

import org.apache.hc.client5.http.impl.async.CloseableHttpAsyncClient;
import org.apache.hc.core5.concurrent.FutureCallback;
import org.apache.hc.core5.function.Supplier;
import org.apache.hc.core5.http.HttpHost;
import org.apache.hc.core5.http.nio.AsyncPushConsumer;
import org.apache.hc.core5.http.nio.AsyncRequestProducer;
import org.apache.hc.core5.http.nio.AsyncResponseConsumer;
import org.apache.hc.core5.http.nio.HandlerFactory;
import org.apache.hc.core5.http.protocol.HttpContext;
import org.apache.hc.core5.io.CloseMode;
import org.apache.hc.core5.reactor.IOReactorStatus;
import org.apache.hc.core5.util.TimeValue;

/** Asynchronous client rejecting every request and failing to close. */
final class BrokenAsyncClient extends CloseableHttpAsyncClient {

    @Override
    protected <T> Future<T> doExecute(HttpHost target, AsyncRequestProducer requestProducer,
            AsyncResponseConsumer<T> responseConsumer, HandlerFactory<AsyncPushConsumer> pushHandlerFactory,
            HttpContext context, FutureCallback<T> callback) {
        throw new IllegalStateException("broken");
    }

    @Override
    public void register(String hostname, String uriPattern, Supplier<AsyncPushConsumer> supplier) {
        // No push support
    }

    @Override
    public void start() {
        // Nothing to start
    }

    @Override
    public IOReactorStatus getStatus() {
        return IOReactorStatus.ACTIVE;
    }

    @Override
    public void awaitShutdown(TimeValue waitTime) {
        // Nothing to await
    }

    @Override
    public void initiateShutdown() {
        // Nothing to shut down
    }

    @Override
    public void close(CloseMode closeMode) {
        // Nothing to close
    }

    @Override
    public void close() throws IOException {
        throw new IOException("broken");
    }
}
