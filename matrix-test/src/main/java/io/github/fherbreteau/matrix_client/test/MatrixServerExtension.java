package io.github.fherbreteau.matrix_client.test;

import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolutionException;
import org.junit.jupiter.api.extension.ParameterResolver;

import io.github.fherbreteau.matrix_client.test.internal.MatrixServerRegistry;

/** JUnit extension that starts and shares configuration-keyed Synapse containers. */
public final class MatrixServerExtension implements BeforeAllCallback, ExecutionCondition, ParameterResolver {

    /**
     * Default constructor for Javadocs
     */
    public MatrixServerExtension() {
        // Default constructor for javadoc
    }

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        boolean enabled = Boolean.getBoolean("matrix.synapse.integration") && context.getTestClass().map(testClass -> {
            EnableMatrix annotation = testClass.getAnnotation(EnableMatrix.class);
            return annotation != null && annotation.enabled();
        }).orElse(false);
        return enabled ? ConditionEvaluationResult.enabled("Matrix server integration profile enabled")
                : ConditionEvaluationResult
                        .disabled("Enable @EnableMatrix and activate the synapse-integration Maven profile");
    }

    @Override
    public void beforeAll(ExtensionContext context) {
        EnableMatrix annotation = context.getRequiredTestClass().getAnnotation(EnableMatrix.class);
        if (annotation == null || !annotation.enabled()) {
            throw new IllegalStateException("@EnableMatrix must be enabled before starting a Matrix server");
        }
        MatrixServerConfiguration configuration = configuration(annotation);
        MatrixServer server = testServerFactory.acquire(configuration);
        context.getStore(ExtensionContext.Namespace.create(MatrixServerExtension.class)).put(MatrixServer.class,
                server);
    }

    private static ExtensionTestFactory testServerFactory = MatrixServerRegistry::acquire;

    @FunctionalInterface
    interface ExtensionTestFactory {
        MatrixServer acquire(MatrixServerConfiguration configuration);
    }

    static void setTestServerFactory(ExtensionTestFactory factory) {
        testServerFactory = factory;
    }

    static void resetTestServerFactory() {
        testServerFactory = MatrixServerRegistry::acquire;
    }

    private static MatrixServerConfiguration configuration(EnableMatrix annotation) {
        return new MatrixServerConfiguration(annotation.image(), annotation.refreshTokens(),
                annotation.userRegistration(), annotation.mediaRepository(), rateLimitSettings(annotation.rateLimits()),
                annotation.adminsOnlyInvitations(), annotation.testUserAdmin(), annotation.testUserLocalpart(),
                annotation.testUserPassword(),
                Arrays.stream(annotation.applicationServices()).map(MatrixServerExtension::toRegistration).toList());
    }

    private static Map<EnableMatrix.RateLimitName, MatrixServerConfiguration.RateLimitSettings> rateLimitSettings(
            EnableMatrix.RateLimit[] rateLimits) {
        EnumMap<EnableMatrix.RateLimitName, MatrixServerConfiguration.RateLimitSettings> settings = new EnumMap<>(
                EnableMatrix.RateLimitName.class);
        for (EnableMatrix.RateLimit rateLimit : rateLimits) {
            if (rateLimit.perSecond() < 0 && rateLimit.burstCount() < 0) {
                throw new IllegalArgumentException("A rate-limit override must set at least one numeric value");
            }
            MatrixServerConfiguration.RateLimitSettings value = new MatrixServerConfiguration.RateLimitSettings(
                    rateLimit.perSecond() < 0 ? null : rateLimit.perSecond(),
                    rateLimit.burstCount() < 0 ? null : rateLimit.burstCount());
            if (settings.putIfAbsent(rateLimit.name(), value) != null) {
                throw new IllegalArgumentException("Duplicate rate-limit configuration: " + rateLimit.name());
            }
        }
        return settings;
    }

    private static ApplicationServiceRegistration toRegistration(EnableMatrix.ApplicationService service) {
        return new ApplicationServiceRegistration(service.id(), service.asToken(), service.hsToken(),
                service.senderLocalpart(),
                Arrays.stream(service.users()).map(MatrixServerExtension::toNamespace).toList(),
                Arrays.stream(service.rooms()).map(MatrixServerExtension::toNamespace).toList(),
                Arrays.stream(service.aliases()).map(MatrixServerExtension::toNamespace).toList(),
                service.rateLimited());
    }

    private static ApplicationServiceRegistration.Namespace toNamespace(EnableMatrix.Namespace namespace) {
        return new ApplicationServiceRegistration.Namespace(namespace.regex(), namespace.exclusive());
    }

    @Override
    public boolean supportsParameter(ParameterContext parameterContext, ExtensionContext extensionContext)
            throws ParameterResolutionException {
        Parameter parameter = parameterContext.getParameter();
        return parameter.getType() == MatrixServer.class && extensionContext.getTestClass().map(testClass -> {
            EnableMatrix annotation = testClass.getAnnotation(EnableMatrix.class);
            return annotation != null && annotation.enabled();
        }).orElse(false);
    }

    @Override
    public Object resolveParameter(ParameterContext parameterContext, ExtensionContext extensionContext)
            throws ParameterResolutionException {
        return extensionContext.getStore(ExtensionContext.Namespace.create(MatrixServerExtension.class))
                .get(MatrixServer.class, MatrixServer.class);
    }
}
