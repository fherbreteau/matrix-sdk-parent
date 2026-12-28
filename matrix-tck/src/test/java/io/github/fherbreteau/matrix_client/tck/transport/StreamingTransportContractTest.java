package io.github.fherbreteau.matrix_client.tck.transport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.SequenceInputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MatrixClientFactory;
import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.gson.GsonJsonCodec;

/** Streaming, asynchronous cancellation and ownership behaviour every transport must share. */
@Timeout(30)
abstract class StreamingTransportContractTest {

    private static final int CHUNK = 1 << 20;

    private HttpServer server;
    private ExecutorService executor;

    abstract Transport createTransport();

    @BeforeEach
    void startServer() throws IOException {
        executor = Executors.newCachedThreadPool();
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(executor);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
        executor.shutdownNow();
    }

    private URI url(String path) {
        return URI.create("http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort() + path);
    }

    private static void reply(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private StreamingRequest get(String path) {
        return new StreamingRequest(Method.GET, url(path), Map.of(), null, -1);
    }

    private Request buffered(String path) {
        return new Request(Method.GET, url(path), Map.of(), null);
    }

    @Test
    void deliversALargeBodyBeforeItIsFullySent() throws Exception {
        int chunks = 32;
        CountDownLatch firstChunkRead = new CountDownLatch(1);
        server.createContext("/large", exchange -> {
            exchange.sendResponseHeaders(200, (long) CHUNK * chunks);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(new byte[CHUNK]);
                output.flush();
                // A transport buffering the whole body never releases this latch
                if (firstChunkRead.await(10, TimeUnit.SECONDS)) {
                    for (int i = 1; i < chunks; i++) {
                        output.write(new byte[CHUNK]);
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        try (Transport transport = createTransport();
                StreamingResponse response = transport.executeStreaming(get("/large"))) {
            assertThat(transport.supportsStreaming()).isTrue();
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body().readNBytes(CHUNK)).hasSize(CHUNK);
            firstChunkRead.countDown();
            assertThat(response.body().transferTo(OutputStream.nullOutputStream()))
                    .isEqualTo((long) CHUNK * (chunks - 1));
        }
    }

    @Test
    void uploadsAStreamOnceWithoutClosingIt() throws Exception {
        List<String> received = new CopyOnWriteArrayList<>();
        server.createContext("/upload", exchange -> {
            received.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8) + ' '
                    + exchange.getRequestHeaders().getFirst("Content-Length") + ' '
                    + exchange.getRequestHeaders().getFirst("Content-Type"));
            reply(exchange, 200, "ok");
        });
        try (Transport transport = createTransport()) {
            for (long length : new long[] { 5, -1, 0 }) {
                AtomicBoolean closed = new AtomicBoolean();
                InputStream body = new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)) {
                    @Override
                    public void close() {
                        closed.set(true);
                    }
                };
                try (StreamingResponse response = transport.executeStreaming(new StreamingRequest(Method.POST,
                        url("/upload"), Map.of("Content-Type", "image/png"), body, length))) {
                    assertThat(response.body().readAllBytes()).asString(StandardCharsets.UTF_8).isEqualTo("ok");
                }
                assertThat(closed).isFalse();
            }
        }
        assertThat(received).containsExactly("hello 5 image/png", "hello null image/png", " 0 image/png");
    }

    @Test
    void failsWhenTheUploadStreamIsShorterThanDeclared() throws Exception {
        server.createContext("/upload", exchange -> {
            exchange.getRequestBody().readAllBytes();
            reply(exchange, 200, "ok");
        });
        try (Transport transport = createTransport(); InputStream body = new ByteArrayInputStream(new byte[3])) {
            StreamingRequest request = new StreamingRequest(Method.PUT, url("/upload"), Map.of(), body, 10);
            assertThatExceptionOfType(TransportMatrixException.class)
                    .isThrownBy(() -> transport.executeStreaming(request));
        }
    }

    @Test
    void closingEarlyAbandonsTheTransfer() throws Exception {
        CountDownLatch disconnected = new CountDownLatch(1);
        endless("/endless", new CountDownLatch(1), disconnected);
        try (Transport transport = createTransport()) {
            StreamingResponse response = transport.executeStreaming(get("/endless"));
            assertThat(response.body().read()).isNotNegative();
            response.close();
            response.close();

            assertThat(disconnected.await(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    @Test
    void reportsAReadFailure() throws Exception {
        server.createContext("/truncated", exchange -> {
            exchange.sendResponseHeaders(200, CHUNK);
            exchange.getResponseBody().write(new byte[10]);
            exchange.getResponseBody().flush();
            exchange.close();
        });
        try (Transport transport = createTransport();
                StreamingResponse response = transport.executeStreaming(get("/truncated"))) {
            InputStream body = response.body();
            assertThatExceptionOfType(IOException.class).isThrownBy(body::readAllBytes);
        }
    }

    @Test
    void reportsCommunicationFailures() {
        StreamingRequest request = new StreamingRequest(Method.GET, URI.create("http://127.0.0.1:1/"), null, null, -1);
        try (Transport transport = createTransport()) {
            assertThatExceptionOfType(TransportMatrixException.class)
                    .isThrownBy(() -> transport.executeStreaming(request));
            assertThat(transport.executeStreamingAsync(request)).failsWithin(10, TimeUnit.SECONDS).withThrowableThat()
                    .withCauseInstanceOf(TransportMatrixException.class);
            assertThat(
                    transport.executeAsync(new Request(Method.GET, URI.create("http://127.0.0.1:1/"), Map.of(), null)))
                    .failsWithin(10, TimeUnit.SECONDS).withThrowableThat()
                    .withCauseInstanceOf(TransportMatrixException.class);
        }
    }

    @Test
    void asynchronousResponsesMatchSynchronousOnes() throws Exception {
        server.createContext("/error", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.getResponseHeaders().add("X-Repeated", "first");
            exchange.getResponseHeaders().add("X-Repeated", "second");
            reply(exchange, 404, "{}");
        });
        try (Transport transport = createTransport()) {
            Response sync = transport.execute(buffered("/error"));
            Response async = transport.executeAsync(buffered("/error")).get(10, TimeUnit.SECONDS);

            assertThat(async.statusCode()).isEqualTo(sync.statusCode()).isEqualTo(404);
            assertThat(async.body()).isEqualTo(sync.body()).isEqualTo("{}");
            assertThat(async.getHeader("x-repeated")).isEqualTo(sync.getHeader("x-repeated"))
                    .isEqualTo("first, second");
            try (StreamingResponse streamed = transport.executeStreamingAsync(get("/error")).get(10,
                    TimeUnit.SECONDS)) {
                assertThat(streamed.statusCode()).isEqualTo(404);
                assertThat(streamed.getHeader("x-repeated")).isEqualTo("first, second");
            }
        }
    }

    @Test
    void cancellationReachesTheServer() throws Exception {
        CountDownLatch received = new CountDownLatch(1);
        CountDownLatch disconnected = new CountDownLatch(1);
        endless("/slow", received, disconnected);
        try (Transport transport = createTransport()) {
            CompletableFuture<Response> future = transport.executeAsync(buffered("/slow"));
            assertThat(received.await(10, TimeUnit.SECONDS)).isTrue();

            assertThat(future.cancel(true)).isTrue();

            assertThat(disconnected.await(10, TimeUnit.SECONDS)).isTrue();
            assertThat(future).isCancelled();
        }
    }

    @Test
    void cancellationBeforeTheResponseReachesTheServer() throws Exception {
        CountDownLatch received = new CountDownLatch(2);
        CountDownLatch cancelled = new CountDownLatch(1);
        CountDownLatch disconnected = new CountDownLatch(2);
        server.createContext("/held", exchange -> {
            received.countDown();
            try {
                if (cancelled.await(10, TimeUnit.SECONDS)) {
                    writeForever(exchange);
                }
            } catch (IOException e) {
                disconnected.countDown();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        try (Transport transport = createTransport()) {
            CompletableFuture<Response> bufferedCall = transport.executeAsync(buffered("/held"));
            CompletableFuture<StreamingResponse> streamingCall = transport.executeStreamingAsync(get("/held"));
            assertThat(received.await(10, TimeUnit.SECONDS)).isTrue();

            assertThat(bufferedCall.cancel(true)).isTrue();
            assertThat(streamingCall.cancel(true)).isTrue();
            cancelled.countDown();

            assertThat(disconnected.await(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    @Test
    void closingAClientLeavesAnInjectedTransportOpen() throws Exception {
        server.createContext("/ok", exchange -> reply(exchange, 200, "ok"));
        server.createContext("/_matrix/client/versions",
                exchange -> reply(exchange, 200, "{\"versions\":[\"v1.10\"]}"));
        try (Transport transport = createTransport()) {
            MatrixClient client = MatrixClientFactory.factory(url("")).jsonCodec(new GsonJsonCodec())
                    .transport(transport).withAccessToken("@alice:matrix.example", "token").discover(false).build();
            client.close();

            assertThat(transport.execute(buffered("/ok")).body()).isEqualTo("ok");
        }
    }

    @Test
    void uploadsWithoutBufferingTheWholeBody() throws Exception {
        CountDownLatch firstChunkReceived = new CountDownLatch(1);
        server.createContext("/upload", exchange -> {
            InputStream body = exchange.getRequestBody();
            body.readNBytes(CHUNK / 2);
            firstChunkReceived.countDown();
            body.transferTo(OutputStream.nullOutputStream());
            reply(exchange, 200, "ok");
        });
        try (Transport transport = createTransport()) {
            for (long length : new long[] { 2L * CHUNK, -1 }) {
                // The second half is only produced once the server has the first one
                InputStream body = new SequenceInputStream(new ByteArrayInputStream(new byte[CHUNK]),
                        gated(firstChunkReceived, CHUNK));
                try (body;
                        StreamingResponse response = transport.executeStreaming(
                                new StreamingRequest(Method.POST, url("/upload"), Map.of(), body, length))) {
                    assertThat(response.statusCode()).isEqualTo(200);
                }
            }
        }
    }

    @Test
    void cancellingAnUploadReachesTheServer() throws Exception {
        CountDownLatch receiving = new CountDownLatch(1);
        CountDownLatch disconnected = new CountDownLatch(1);
        server.createContext("/upload", exchange -> {
            try {
                InputStream body = exchange.getRequestBody();
                body.readNBytes(1024);
                receiving.countDown();
                body.transferTo(OutputStream.nullOutputStream());
            } finally {
                // The body never ends, so reading stops only when the client abandons it
                disconnected.countDown();
            }
        });
        InputStream endlessBody = new InputStream() {
            @Override
            public int read() {
                return 0;
            }

            @Override
            public int read(byte[] buffer, int offset, int count) {
                // Paced: an abortive close while data is in flight may never reach the peer (see the contract doc)
                LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1));
                return Math.min(count, 1024);
            }
        };
        try (Transport transport = createTransport()) {
            CompletableFuture<StreamingResponse> future = transport.executeStreamingAsync(
                    new StreamingRequest(Method.POST, url("/upload"), Map.of(), endlessBody, -1));
            assertThat(receiving.await(10, TimeUnit.SECONDS)).isTrue();

            assertThat(future.cancel(true)).isTrue();

            assertThat(disconnected.await(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    /** Zeros produced once the latch opens; only reads are overridden, so no transfer shortcut skips the gate. */
    private static InputStream gated(CountDownLatch gate, int size) {
        return new InputStream() {
            private int remaining = size;

            @Override
            public int read() {
                byte[] single = new byte[1];
                return read(single, 0, 1) < 0 ? -1 : 0;
            }

            @Override
            public int read(byte[] buffer, int offset, int count) {
                awaitUpload(gate);
                if (remaining == 0) {
                    return -1;
                }
                int produced = Math.min(count, remaining);
                Arrays.fill(buffer, offset, offset + produced, (byte) 0);
                remaining -= produced;
                return produced;
            }
        };
    }

    private static void awaitUpload(CountDownLatch received) {
        try {
            if (!received.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("The body was not sent while it was produced");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void endless(String path, CountDownLatch received, CountDownLatch disconnected) {
        server.createContext(path, exchange -> {
            received.countDown();
            try {
                writeForever(exchange);
            } catch (IOException e) {
                disconnected.countDown();
            }
        });
    }

    private static void writeForever(HttpExchange exchange) throws IOException {
        exchange.sendResponseHeaders(200, 0);
        OutputStream output = exchange.getResponseBody();
        while (true) {
            output.write(new byte[8192]);
            output.flush();
        }
    }
}
