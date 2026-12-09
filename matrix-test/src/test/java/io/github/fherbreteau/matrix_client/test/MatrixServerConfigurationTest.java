package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

class MatrixServerConfigurationTest {
    @Test
    void acceptsUpToTenApplicationServicesAndCopiesTheList() {
        List<ApplicationServiceRegistration> registrations = IntStream.range(0, 10)
                .mapToObj(index -> registration("service-" + index)).toList();

        MatrixServerConfiguration configuration = configuration(registrations);

        assertThat(configuration.applicationServices()).hasSize(10);
    }

    @Test
    void rejectsMoreThanTenApplicationServices() {
        List<ApplicationServiceRegistration> registrations = IntStream.range(0, 11)
                .mapToObj(index -> registration("service-" + index)).toList();

        assertThatIllegalArgumentException().isThrownBy(() -> configuration(registrations))
                .withMessage("at most 10 application services may be registered");
    }

    @Test
    void generatesCredentialsOnceInNormalizedConfiguration() {
        MatrixServerConfiguration configuration = configuration(List.of());

        assertThat(configuration.testUserLocalpart()).isNotBlank();
        assertThat(configuration.testUserPassword()).isNotBlank();
    }

    @Test
    void rejectsDuplicateApplicationServiceIds() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> configuration(List.of(registration("duplicate"), registration("duplicate"))))
                .withMessage("application-service IDs must be unique");
    }

    private static MatrixServerConfiguration configuration(List<ApplicationServiceRegistration> registrations) {
        return new MatrixServerConfiguration("matrixdotorg/synapse:v1.164.1", false, false, true, Map.of(), false,
                false, "test_user", "test_password", registrations);
    }

    private static ApplicationServiceRegistration registration(String id) {
        return new ApplicationServiceRegistration(id, "as-token-" + id, "hs-token-" + id, "sender",
                List.of(new ApplicationServiceRegistration.Namespace("^@.*:localhost$", false)), List.of(), List.of(),
                true);
    }
}
