package io.github.fherbreteau.matrix_client.test;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Immutable Synapse startup configuration used as a container reuse key. */
public record MatrixServerConfiguration(String image, boolean refreshTokens, boolean userRegistration,
        boolean mediaRepository, Map<EnableMatrix.RateLimitName, RateLimitSettings> rateLimits,
        boolean adminsOnlyInvitations, boolean testUserAdmin, String testUserLocalpart, String testUserPassword,
        List<ApplicationServiceRegistration> applicationServices) {

    /** An independently configurable two-parameter rate limit. */
    public record RateLimitSettings(Double perSecond, Double burstCount) {
        /** Validates configured rate-limit values. */
        public RateLimitSettings {
            validateLimit(perSecond, "perSecond");
            validateLimit(burstCount, "burstCount");
        }

        private static void validateLimit(Double value, String name) {
            if (value != null && (!Double.isFinite(value) || value < 0)) {
                throw new IllegalArgumentException(name + " must be finite and non-negative");
            }
        }
    }

    private static Map<EnableMatrix.RateLimitName, RateLimitSettings> immutableRateLimits(
            Map<EnableMatrix.RateLimitName, RateLimitSettings> settings) {
        Objects.requireNonNull(settings, "rateLimits");
        EnumMap<EnableMatrix.RateLimitName, RateLimitSettings> copy = new EnumMap<>(EnableMatrix.RateLimitName.class);
        copy.putAll(settings);
        return Collections.unmodifiableMap(copy);
    }

    /** Creates and validates a server configuration. */
    public MatrixServerConfiguration {
        testUserLocalpart = testUserLocalpart == null ? "" : testUserLocalpart;
        testUserPassword = testUserPassword == null ? "" : testUserPassword;
        rateLimits = immutableRateLimits(rateLimits);
        Objects.requireNonNull(image, "image");
        if (testUserLocalpart.isBlank()) {
            testUserLocalpart = "test_" + UUID.randomUUID().toString().replace("-", "");
        }
        if (testUserPassword.isBlank()) {
            testUserPassword = UUID.randomUUID().toString() + UUID.randomUUID();
        }
        if (image.isBlank() || image.endsWith(":latest") || image.equals("latest") || image.endsWith("@latest")
                || image.indexOf(':') < 0 && image.indexOf('@') < 0) {
            throw new IllegalArgumentException("image must be a pinned, non-latest image reference");
        }
        applicationServices = List.copyOf(Objects.requireNonNull(applicationServices, "applicationServices"));
        if (applicationServices.size() > 10) {
            throw new IllegalArgumentException("at most 10 application services may be registered");
        }
        long distinctIds = applicationServices.stream().map(ApplicationServiceRegistration::id).distinct().count();
        if (distinctIds != applicationServices.size()) {
            throw new IllegalArgumentException("application-service IDs must be unique");
        }
        for (ApplicationServiceRegistration registration : applicationServices) {
            if (registration.users().isEmpty() && registration.rooms().isEmpty() && registration.aliases().isEmpty()) {
                throw new IllegalArgumentException("each application service must define at least one namespace");
            }
        }
    }

}
