package io.github.fherbreteau.matrix_client.core.internal;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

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
            } else if (!result.isDone()) {
                try {
                    CompletableFuture<R> following = next.apply(value);
                    cancelWith(result, following);
                    following.whenComplete((followingValue, followingFailure) -> {
                        if (followingFailure != null) {
                            result.completeExceptionally(followingFailure);
                        } else {
                            result.complete(followingValue);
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

    // A result completed exceptionally by the caller (cancellation or timeout) no longer needs its source.
    private static void cancelWith(CompletableFuture<?> result, CompletableFuture<?> source) {
        result.whenComplete((value, failure) -> {
            if (failure != null) {
                source.cancel(true);
            }
        });
    }
}
