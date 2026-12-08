package io.github.fherbreteau.matrix_client.test.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.test.EnableMatrix;
import io.github.fherbreteau.matrix_client.test.MatrixServerConfiguration;

class RateLimitYamlTest {
    @Test
    void writesIndependentSimpleAndNestedRateLimitOverrides() throws IOException {
        Map<EnableMatrix.RateLimitName, MatrixServerConfiguration.RateLimitSettings> rateLimits = Map.of(
                EnableMatrix.RateLimitName.MESSAGE, new MatrixServerConfiguration.RateLimitSettings(0.5, 12.0),
                EnableMatrix.RateLimitName.LOGIN_ACCOUNT, new MatrixServerConfiguration.RateLimitSettings(0.25, null),
                EnableMatrix.RateLimitName.JOINS_LOCAL, new MatrixServerConfiguration.RateLimitSettings(null, 8.0));
        MatrixServerConfiguration configuration = new MatrixServerConfiguration("matrixdotorg/synapse:v1.164.1", false,
                false, true, rateLimits, false, false, "rate_test", "password", List.of());
        var directory = SynapseContainer.createConfigurationDirectory(configuration, "secret");

        String yaml = Files.readString(directory.resolve("homeserver.yaml"));

        assertThat(yaml).contains("rc_message:\n  per_second: 0.5\n  burst_count: 12.0")
                .contains("rc_login:\n  account:\n    per_second: 0.25")
                .contains("rc_joins:\n  local:\n    burst_count: 8.0");
        SynapseContainer.deleteDirectory(directory);
    }
}
