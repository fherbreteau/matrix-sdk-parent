package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FuturesTest {

    private final StackOverflowError error = new StackOverflowError("too deep");

    @Test
    @DisplayName("An error thrown while reading a result completes the future")
    void completesOnError() {
        CompletableFuture<Object> result = Futures.apply(CompletableFuture.completedFuture("value"), value -> {
            throw error;
        });

        assertThat(result).isCompletedExceptionally();
        assertThat(result.handle((value, failure) -> failure).join()).isSameAs(error);
    }

    @Test
    @DisplayName("An error thrown while recovering from a failure completes the future")
    void completesOnErrorDuringRecovery() {
        CompletableFuture<Object> result = Futures
                .recover(CompletableFuture.failedFuture(new IllegalStateException("first")), failure -> {
                    throw error;
                });

        assertThat(result.handle((value, failure) -> failure).join()).isSameAs(error);
    }
}
