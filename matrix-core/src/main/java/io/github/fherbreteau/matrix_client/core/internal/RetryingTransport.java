package io.github.fherbreteau.matrix_client.core.internal;

import static java.lang.System.Logger.Level.DEBUG;

import java.time.Duration;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import io.github.fherbreteau.matrix_client.core.RetryPolicy;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

/**
 * Sends a request answered with HTTP 429 again, as the {@link RetryPolicy} allows. It is the innermost decorator: the
 * request it sends again already carries the identity and the access token set by the others. Streaming requests are
 * not retried, as their body can only be read once.
 * <p>
 * Components which resend on their own must use the transport below this one.
 */
public final class RetryingTransport implements Transport {

    private static final System.Logger LOGGER = System.getLogger(RetryingTransport.class.getName());
    private static final int TOO_MANY_REQUESTS = 429;
    private static final long DEFAULT_DELAY_MS = 1_000L;
    private static final long NO_RETRY = -1L;

    private final Transport delegate;
    private final RetryPolicy policy;
    private final ErrorHandler errorHandler;
    private final Set<CompletableFuture<Boolean>> pauses = ConcurrentHashMap.newKeySet();
    private volatile boolean stopped;

    public RetryingTransport(Transport delegate, JsonCodec codec, RetryPolicy policy) {
        this.delegate = delegate;
        this.policy = policy;
        this.errorHandler = new ErrorHandler(codec);
    }

    @Override
    public Response execute(Request request) {
        Response response = delegate.execute(request);
        for (int attempt = 1; attempt < policy.maxAttempts(); attempt++) {
            long delay = retryDelay(response, attempt);
            if (delay == NO_RETRY || !await(pause(delay))) {
                break;
            }
            response = delegate.execute(request);
        }
        return response;
    }

    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        return attemptAsync(request, 1);
    }

    private CompletableFuture<Response> attemptAsync(Request request, int attempt) {
        return Futures.compose(delegate.executeAsync(request), response -> {
            long delay = attempt < policy.maxAttempts() ? retryDelay(response, attempt) : NO_RETRY;
            if (delay == NO_RETRY) {
                return CompletableFuture.completedFuture(response);
            }
            return Futures.compose(pause(delay),
                    resume -> Boolean.TRUE.equals(resume) ? attemptAsync(request, attempt + 1)
                            : CompletableFuture.completedFuture(response));
        });
    }

    @Override
    public boolean supportsStreaming() {
        return delegate.supportsStreaming();
    }

    @Override
    public StreamingResponse executeStreaming(StreamingRequest request) {
        return delegate.executeStreaming(request);
    }

    @Override
    public CompletableFuture<StreamingResponse> executeStreamingAsync(StreamingRequest request) {
        return delegate.executeStreamingAsync(request);
    }

    /**
     * Ends the pending delays and stops retrying, without closing the underlying transport.
     */
    public void stop() {
        stopped = true;
        pauses.forEach(pause -> pause.complete(false));
    }

    @Override
    public void close() {
        stop();
        delegate.close();
    }

    private long retryDelay(Response response, int attempt) {
        if (stopped || response.statusCode() != TOO_MANY_REQUESTS) {
            return NO_RETRY;
        }
        long delay;
        try {
            delay = errorHandler.retryDelay(response);
        } catch (CodecMatrixException e) {
            // An invalid delay is reported to the caller with the response.
            return NO_RETRY;
        }
        Duration maxDelay = policy.maxDelay();
        if (delay == 0) {
            delay = backoff(attempt, maxDelay).toMillis();
        } else if (Duration.ofMillis(delay).compareTo(maxDelay) > 0) {
            return NO_RETRY;
        }
        LOGGER.log(DEBUG, "Rate limited, sending the request again in {0} ms", delay);
        return delay;
    }

    // The delay after the given attempt when the server asks for none.
    static Duration backoff(int attempt, Duration maxDelay) {
        Duration backoff = Duration.ofMillis(DEFAULT_DELAY_MS << Math.min(attempt - 1, 30));
        return backoff.compareTo(maxDelay) < 0 ? backoff : maxDelay;
    }

    // Completed with true once the delay has elapsed, or with false when retries are stopped.
    private CompletableFuture<Boolean> pause(long delayMillis) {
        CompletableFuture<Boolean> pause = new CompletableFuture<>();
        pauses.add(pause);
        pause.whenComplete((resume, failure) -> pauses.remove(pause));
        if (stopped) {
            pause.complete(false);
        } else {
            CompletableFuture.delayedExecutor(delayMillis, TimeUnit.MILLISECONDS).execute(() -> pause.complete(true));
        }
        return pause;
    }

    private static boolean await(CompletableFuture<Boolean> pause) {
        try {
            return pause.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            pause.cancel(false);
            return false;
        } catch (ExecutionException e) {
            throw new IllegalStateException("A retry delay cannot fail", e);
        }
    }
}
