package io.github.fherbreteau.matrix_client.test.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.test.MatrixServerConfiguration;

class MatrixServerRegistryTest {
    private static final MatrixServerConfiguration CONFIGURATION = new MatrixServerConfiguration(
            "matrixdotorg/synapse:v1.164.1", false, false, true, Map.of(), false, false, "user", "password", List.of());

    @AfterEach
    void cleanUpRegistry() {
        MatrixServerRegistry.closeAll();
        MatrixServerRegistry.resetServerFactoryForTesting();
    }

    @Test
    void failsWhenConfigurationHasNoStartedServer() {
        assertThatIllegalStateException().isThrownBy(() -> MatrixServerRegistry.get(CONFIGURATION))
                .withMessage("Matrix server was not started for this configuration");
    }

    @Test
    void reusesOneServerForEqualConfigurationsAndClosesAtSessionEnd() {
        AtomicInteger factoryCalls = new AtomicInteger();
        AtomicInteger closeCalls = new AtomicInteger();
        RegistryTestServer server = new RegistryTestServer(closeCalls, false);
        MatrixServerRegistry.setServerFactoryForTesting(configuration -> {
            factoryCalls.incrementAndGet();
            return server;
        });

        assertThat(MatrixServerRegistry.acquire(CONFIGURATION)).isSameAs(server);
        assertThat(MatrixServerRegistry.acquire(CONFIGURATION)).isSameAs(server);
        assertThat(MatrixServerRegistry.get(CONFIGURATION)).isSameAs(server);
        assertThat(factoryCalls).hasValue(1);

        MatrixServerRegistry.closeAll();

        assertThat(closeCalls).hasValue(1);
        assertThatIllegalStateException().isThrownBy(() -> MatrixServerRegistry.get(CONFIGURATION));
    }

    @Test
    void attemptsToCloseEveryServerAndAggregatesCloseFailures() {
        AtomicInteger closeCalls = new AtomicInteger();
        MatrixServerConfiguration otherConfiguration = new MatrixServerConfiguration("matrixdotorg/synapse:v1.164.1",
                false, false, true, Map.of(), false, false, "other", "password", List.of());
        MatrixServerRegistry.setServerFactoryForTesting(
                configuration -> new RegistryTestServer(closeCalls, configuration.equals(CONFIGURATION)));
        MatrixServerRegistry.acquire(CONFIGURATION);
        MatrixServerRegistry.acquire(otherConfiguration);

        assertThatIllegalStateException().isThrownBy(MatrixServerRegistry::closeAll)
                .withMessage("Unable to close a Matrix test server").havingCause()
                .isInstanceOf(IllegalStateException.class).withMessage("synthetic close failure");
        assertThat(closeCalls).hasValue(2);
        assertThatIllegalStateException().isThrownBy(() -> MatrixServerRegistry.get(CONFIGURATION));
    }
}
