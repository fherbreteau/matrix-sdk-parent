package io.github.fherbreteau.matrix_client.test.internal;

import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.test.ApplicationServiceRegistration;

public class ApplicationServiceRegistrationTest {

    @Test
    void shouldDetectInvalidValues() {
        assertThatIllegalArgumentException().isThrownBy(() -> new ApplicationServiceRegistration("", "as-token",
                "hs-token", "sender", List.of(), List.of(), List.of(), true)).withMessage("id must not be blank");
    }
}
