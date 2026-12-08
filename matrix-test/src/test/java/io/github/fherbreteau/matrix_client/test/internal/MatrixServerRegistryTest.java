package io.github.fherbreteau.matrix_client.test.internal;

import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.test.MatrixServerConfiguration;

public class MatrixServerRegistryTest {

    @Test
    void shouldFailWhenNoServerIsRegistered() {
        MatrixServerConfiguration configuration = new MatrixServerConfiguration("matrixdotorg/synapse:v1.164.1", false,
                false, true, Map.of(), false, false, "user", "password", List.of());

        assertThatIllegalStateException().isThrownBy(() -> MatrixServerRegistry.get(configuration))
                .withMessage("Matrix server was not started for this configuration");
    }
}
