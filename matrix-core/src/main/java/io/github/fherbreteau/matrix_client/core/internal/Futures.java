package io.github.fherbreteau.matrix_client.core.internal;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;

/**
 * Chains futures so that cancelling the result also cancels the step in progress, which the dependent stages of
 * {@link CompletableFuture} do not do.
 */
public final class Futures {

    private Futures() {
    }

    public static <T, R> CompletableFuture<R> compose(CompletableFuture<T> source,
            Function<? super T, CompletableFuture<R>> next) {
        CompletableFuture<R> result = new CompletableFuture<>();
        cancelWith(result, source);
        source.whenComplete((value, failure) -> {
            if (failure != null) {
                result.completeExceptionally(failure);
            } else if (result.isDone()) {
                discard(value);
            } else {
                try {
                    CompletableFuture<R> following = next.apply(value);
                    cancelWith(result, following);
                    following.whenComplete((followingValue, followingFailure) -> {
                        if (followingFailure != null) {
                            result.completeExceptionally(followingFailure);
                        } else if (!result.complete(followingValue)) {
                            discard(followingValue);
                        }
                    });
                } catch (RuntimeException e) {
                    result.completeExceptionally(e);
                }
            }
        });
        return result;
    }

    public static <T, R> CompletableFuture<R> apply(CompletableFuture<T> source,
            Function<? super T, ? extends R> mapper) {
        return compose(source, value -> CompletableFuture.completedFuture(mapper.apply(value)));
    }

    // Nobody else can close a streaming response once its future was cancelled.
    private static void discard(Object value) {
        if (value instanceof StreamingResponse response) {
            response.close();
        }
    }

    // A result completed exceptionally by the caller (cancellation or timeout) no longer needs its source.
    private static void cancelWith(CompletableFuture<?> result, CompletableFuture<?> source) {
        result.whenComplete((value, failure) -> {
            if (failure != null) {
                source.cancel(true);
            }
        });
    }
}
