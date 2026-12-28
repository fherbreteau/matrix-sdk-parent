package io.github.fherbreteau.matrix_client.http.apache5;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.nio.PoolingAsyncClientConnectionManager;
import org.apache.hc.client5.http.nio.AsyncConnectionEndpoint;
import org.apache.hc.core5.concurrent.FutureCallback;
import org.apache.hc.core5.http.protocol.HttpContext;
import org.apache.hc.core5.reactor.ConnectionInitiator;
import org.apache.hc.core5.util.Timeout;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;

class Apache5CancellationTest {

    private final CountDownLatch received = new CountDownLatch(1);

    /**
     * Returns from {@code connect} only once the server has the request, so that HttpClient always replaces the cancel
     * handle of the exchange with the one of the completed connect.
     */
    private final class SlowReturnConnectionManager extends PoolingAsyncClientConnectionManager {

        @Override
        public Future<AsyncConnectionEndpoint> connect(AsyncConnectionEndpoint endpoint, ConnectionInitiator initiator,
                Timeout timeout, Object attachment, HttpContext context,
                FutureCallback<AsyncConnectionEndpoint> callback) {
            Future<AsyncConnectionEndpoint> connecting = super.connect(endpoint, initiator, timeout, attachment,
                    context, callback);
            try {
                assertThat(received.await(10, TimeUnit.SECONDS)).isTrue();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return connecting;
        }
    }

    @Test
    void cancellationClosesAConnectionWhoseCancelHandleWasReplaced() throws Exception {
        // Reaches zero only if the request is sent a second time
        CountDownLatch requests = new CountDownLatch(2);
        CountDownLatch disconnected = new CountDownLatch(1);
        ExecutorService executor = Executors.newCachedThreadPool();
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(executor);
        server.createContext("/slow", exchange -> {
            requests.countDown();
            received.countDown();
            try {
                exchange.sendResponseHeaders(200, 0);
                OutputStream output = exchange.getResponseBody();
                // Slow enough for the client not to run out of memory if the cancellation is lost
                while (true) {
                    output.write(new byte[16]);
                    output.flush();
                    LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(10));
                }
            } catch (IOException e) {
                disconnected.countDown();
            }
        });
        server.start();
        URI url = URI.create(
                "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort() + "/slow");
        try (Apache5HttpTransport transport = new Apache5HttpTransport(HttpClients.createDefault(),
                Apache5HttpTransport.defaultAsyncClient(new SlowReturnConnectionManager()))) {
            CompletableFuture<Response> future = transport.executeAsync(new Request(Method.GET, url, Map.of(), null));

            assertThat(future.cancel(true)).isTrue();

            assertThat(disconnected.await(5, TimeUnit.SECONDS)).isTrue();
            // Leaves the retry strategy of the client the time to send the request again
            assertThat(requests.await(1500, TimeUnit.MILLISECONDS)).isFalse();
            assertThat(requests.getCount()).isOne();
        } finally {
            server.stop(0);
            executor.shutdownNow();
        }
    }
}
