package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class MatrixRateLimitConfigurationTest {
    @Test
    void omitsUnconfiguredRateLimits() {
        MatrixServerConfiguration configuration = configuration(Map.of());

        assertThat(configuration.rateLimits()).isEmpty();
    }

    @Test
    void supportsIndependentPartialOverrides() {
        Map<EnableMatrix.RateLimitName, MatrixServerConfiguration.RateLimitSettings> settings = Map.of(
                EnableMatrix.RateLimitName.MESSAGE, new MatrixServerConfiguration.RateLimitSettings(0.5, null),
                EnableMatrix.RateLimitName.LOGIN_ACCOUNT, new MatrixServerConfiguration.RateLimitSettings(null, 8.0));

        MatrixServerConfiguration configuration = configuration(settings);

        assertThat(configuration.rateLimits()).containsExactlyInAnyOrderEntriesOf(settings);
    }

    @Test
    void rejectsNegativePerSecond() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new MatrixServerConfiguration.RateLimitSettings(-0.1, 2.0))
                .withMessage("perSecond must be finite and non-negative");
    }

    @Test
    void rejectsInfiniteBurstCount() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new MatrixServerConfiguration.RateLimitSettings(1.0, Double.POSITIVE_INFINITY))
                .withMessage("burstCount must be finite and non-negative");
    }

    private static MatrixServerConfiguration configuration(
            Map<EnableMatrix.RateLimitName, MatrixServerConfiguration.RateLimitSettings> settings) {
        return new MatrixServerConfiguration("matrixdotorg/synapse:v1.164.1", false, false, true, settings, false,
                false, "user", "password", List.of());
    }
}
