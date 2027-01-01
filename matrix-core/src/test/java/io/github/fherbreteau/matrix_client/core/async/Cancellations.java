package io.github.fherbreteau.matrix_client.core.async;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

final class Cancellations {

    private Cancellations() {
    }

    /**
     * Waits for the cancellation to reach the request: the transport may receive a request before it is linked to the
     * future of the caller, which then cancels it a moment later.
     */
    static void assertReaches(CompletableFuture<?> request) {
        assertThatThrownBy(() -> request.get(5, TimeUnit.SECONDS)).isInstanceOf(CancellationException.class);
    }
}
