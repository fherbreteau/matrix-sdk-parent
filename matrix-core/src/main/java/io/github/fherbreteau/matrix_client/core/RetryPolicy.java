package io.github.fherbreteau.matrix_client.core;

import java.time.Duration;
import java.util.Objects;

/**
 * How the SDK retries a request answered with HTTP 429. Configure it with
 * {@link MatrixClientFactory#retryPolicy(RetryPolicy)}; without a policy, nothing is retried.
 * <p>
 * The SDK waits for the delay given by the server, in {@code retry_after_ms} or else {@code Retry-After}, before it
 * sends the same request again. When the server gives no usable delay, it waits one second, doubled after each further
 * attempt and limited to {@link #maxDelay()}. The rate-limit error is reported when the last attempt is refused, or
 * without waiting when the server asks for more than {@link #maxDelay()}.
 * <p>
 * Instances are immutable and thread-safe.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#rate-limiting Rate limiting
 */
public final class RetryPolicy {

    private final int maxAttempts;
    private final Duration maxDelay;

    private RetryPolicy(int maxAttempts, Duration maxDelay) {
        this.maxAttempts = maxAttempts;
        this.maxDelay = maxDelay;
    }

    /**
     * Creates a retry policy.
     *
     * @param maxAttempts the largest number of times a request is sent, the first one included
     * @param maxDelay    the longest delay waited between two attempts
     * @return the policy
     * @throws NullPointerException     if {@code maxDelay} is {@code null}
     * @throws IllegalArgumentException if {@code maxAttempts} is less than one, or {@code maxDelay} is negative
     */
    public static RetryPolicy of(int maxAttempts, Duration maxDelay) {
        Objects.requireNonNull(maxDelay, "maxDelay");
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be at least one");
        }
        if (maxDelay.isNegative()) {
            throw new IllegalArgumentException("maxDelay must not be negative");
        }
        return new RetryPolicy(maxAttempts, maxDelay);
    }

    /**
     * Returns the largest number of times a request is sent, the first one included.
     *
     * @return the number of attempts
     */
    public int maxAttempts() {
        return maxAttempts;
    }

    /**
     * Returns the longest delay waited between two attempts.
     *
     * @return the delay
     */
    public Duration maxDelay() {
        return maxDelay;
    }
}
