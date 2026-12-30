package io.github.fherbreteau.matrix_client.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class RetryPolicyTest {

    @Test
    void exposesItsBounds() {
        RetryPolicy policy = RetryPolicy.of(3, Duration.ofSeconds(30));

        assertThat(policy.maxAttempts()).isEqualTo(3);
        assertThat(policy.maxDelay()).isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void rejectsInvalidBounds() {
        assertThatIllegalArgumentException().isThrownBy(() -> RetryPolicy.of(0, Duration.ZERO));
        assertThatIllegalArgumentException().isThrownBy(() -> RetryPolicy.of(1, Duration.ofMillis(-1)));
        assertThatNullPointerException().isThrownBy(() -> RetryPolicy.of(1, null));
    }
}
