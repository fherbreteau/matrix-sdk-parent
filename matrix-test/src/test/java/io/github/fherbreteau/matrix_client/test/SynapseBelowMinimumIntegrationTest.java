package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.UnsupportedServerMatrixException;

@EnableMatrix(image = "matrixdotorg/synapse:v1.106.0")
class SynapseBelowMinimumIntegrationTest {

    @Test
    void refusesAServerBelowTheMinimumVersion(MatrixServer server) {
        assertThatExceptionOfType(UnsupportedServerMatrixException.class)
                .isThrownBy(() -> VersionCompatibilityScenarios.client(server));
    }
}
