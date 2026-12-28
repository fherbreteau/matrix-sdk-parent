package io.github.fherbreteau.matrix_client.core.transport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.JsonCodecTester;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MatrixClientFactory;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;

class MatrixClientFactoryLifecycleTest {

    @Test
    void closesTransportMarkedAsOwnedByFactory() throws Exception {
        AtomicInteger closeCount = new AtomicInteger();
        TrackingTransport transport = new TrackingTransport(closeCount);
        MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.example")
                .jsonCodec(new JsonCodecTester()).withAccessToken("@alice:matrix.example", "token");
        Field transportField = MatrixClientFactory.class.getDeclaredField("transport");
        transportField.setAccessible(true);
        transportField.set(factory, transport);
        Field ownershipField = MatrixClientFactory.class.getDeclaredField("ownsTransport");
        ownershipField.setAccessible(true);
        ownershipField.setBoolean(factory, true);

        MatrixClient client = factory.build();
        client.close();

        assertThat(closeCount).hasValue(1);
    }

    @Test
    void doesNotCloseExplicitTransportWhenClientConstructionFails() {
        AtomicInteger closeCount = new AtomicInteger();
        TrackingTransport transport = new TrackingTransport(closeCount);
        MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.example")
                .jsonCodec(new JsonCodecTester()).transport(transport).authenticator(null);

        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(factory::build);
        assertThat(closeCount).hasValue(0);
        transport.close();
        assertThat(closeCount).hasValue(1);
    }

    private static final class TrackingTransport implements Transport {
        private final AtomicInteger closeCount;

        private TrackingTransport(AtomicInteger closeCount) {
            this.closeCount = closeCount;
        }

        @Override
        public void close() {
            closeCount.incrementAndGet();
        }

        @Override
        public Response execute(Request request) throws MatrixException {
            if (request.url().getPath().endsWith("/_matrix/client/versions")) {
                return new Response(200, Map.of(), JsonCodecTester.SUPPORTED_VERSIONS);
            }
            throw new AssertionError("Unexpected request");
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            throw new AssertionError("Unexpected request");
        }
    }
}
