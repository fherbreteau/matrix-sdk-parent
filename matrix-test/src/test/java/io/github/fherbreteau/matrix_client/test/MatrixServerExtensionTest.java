package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

@ResourceLock("MatrixServerRegistry")
@ResourceLock(Resources.SYSTEM_PROPERTIES)
class MatrixServerExtensionTest {
    private static final String PROFILE_PROPERTY = "matrix.synapse.integration";
    private final MatrixServerExtension extension = new MatrixServerExtension();
    private String originalProfile;

    @BeforeEach
    void rememberProfile() {
        originalProfile = System.getProperty(PROFILE_PROPERTY);
    }

    @AfterEach
    void restoreGlobalState() {
        MatrixServerExtension.resetTestServerFactory();
        if (originalProfile == null) {
            System.clearProperty(PROFILE_PROPERTY);
        } else {
            System.setProperty(PROFILE_PROPERTY, originalProfile);
        }
    }

    @Test
    void disablesClassWhenIntegrationProfileIsAbsent() {
        setProfile(null);
        assertThat(extension.evaluateExecutionCondition(context(EnabledTest.class)).isDisabled()).isTrue();
    }

    @Test
    void disablesClassWhenEnableMatrixAnnotationIsAbsent() {
        setProfile("true");
        assertThat(extension.evaluateExecutionCondition(context(UnannotatedTest.class)).isDisabled()).isTrue();
    }

    @Test
    void disablesClassWhenAnnotationIsDisabled() {
        setProfile("true");
        assertThat(extension.evaluateExecutionCondition(context(DisabledTest.class)).isDisabled()).isTrue();
    }

    @Test
    void enablesAnnotatedClassWhenIntegrationProfileIsActive() {
        setProfile("true");
        ConditionEvaluationResult result = extension.evaluateExecutionCondition(context(EnabledTest.class));
        assertThat(result.isDisabled()).isFalse();
    }

    @Test
    void beforeAllBuildsConfigurationAndStoresTheCreatedServer() throws Exception {
        MatrixServer server = new FakeServer();
        MatrixServerExtension.setTestServerFactory(configuration -> {
            assertThat(configuration.image()).isEqualTo("matrixdotorg/synapse:v1.164.1");
            assertThat(configuration.applicationServices()).hasSize(1);
            return server;
        });
        ExtensionContext context = context(EnabledTest.class);
        extension.beforeAll(context);

        assertThat(extension.resolveParameter(parameter(parameter(MatrixServer.class)), context)).isSameAs(server);
    }

    @Test
    void rejectsBeforeAllWhenAnnotationIsMissingOrDisabled() {
        assertThatIllegalStateException().isThrownBy(() -> extension.beforeAll(context(UnannotatedTest.class)))
                .withMessage("@EnableMatrix must be enabled before starting a Matrix server");
        assertThatIllegalStateException().isThrownBy(() -> extension.beforeAll(context(DisabledTest.class)))
                .withMessage("@EnableMatrix must be enabled before starting a Matrix server");
    }

    @Test
    void supportsOnlyMatrixServerParametersOnEnabledClasses() throws Exception {
        ExtensionContext enabled = context(EnabledTest.class);
        ExtensionContext disabled = context(DisabledTest.class);
        Parameter serverParameter = parameter(MatrixServer.class);
        Parameter stringParameter = parameter(String.class);

        assertThat(extension.supportsParameter(parameter(serverParameter), enabled)).isTrue();
        assertThat(extension.supportsParameter(parameter(stringParameter), enabled)).isFalse();
        assertThat(extension.supportsParameter(parameter(serverParameter), disabled)).isFalse();
    }

    @Test
    void resolvesMatrixServerFromExtensionStore() throws Exception {
        MatrixServer server = new FakeServer();
        ExtensionContext context = context(EnabledTest.class);
        MatrixServerExtension.setTestServerFactory(configuration -> server);
        extension.beforeAll(context);
        Parameter parameter = parameter(MatrixServer.class);

        assertThat(extension.resolveParameter(parameter(parameter), context)).isSameAs(server);
    }

    @Test
    void resolvesAnnotationCarriedByAComposedAnnotation() throws Exception {
        setProfile("true");
        MatrixServer server = new FakeServer();
        MatrixServerExtension.setTestServerFactory(configuration -> {
            assertThat(configuration.userRegistration()).isTrue();
            return server;
        });
        ExtensionContext context = context(ComposedTest.class);

        assertThat(extension.evaluateExecutionCondition(context).isDisabled()).isFalse();
        extension.beforeAll(context);
        assertThat(extension.supportsParameter(parameter(parameter(MatrixServer.class)), context)).isTrue();
        assertThat(extension.resolveParameter(parameter(parameter(MatrixServer.class)), context)).isSameAs(server);
    }

    // JUnit closes the closeable values of a store with its context, while other classes still use the server.
    @Test
    void doesNotStoreACloseableServer() {
        MatrixServer server = (MatrixServer) Proxy.newProxyInstance(MatrixServer.class.getClassLoader(),
                new Class<?>[] { MatrixServer.class, AutoCloseable.class }, (proxy, method, args) -> {
                    throw new UnsupportedOperationException(method.getName());
                });
        MatrixServerExtension.setTestServerFactory(configuration -> server);
        ExtensionContext context = context(EnabledTest.class);

        extension.beforeAll(context);

        Object stored = context.getStore(ExtensionContext.Namespace.create(MatrixServerExtension.class))
                .get(MatrixServer.class);
        assertThat(stored).isNotNull().isNotInstanceOf(AutoCloseable.class);
    }

    private void setProfile(String value) {
        if (value == null) {
            System.clearProperty(PROFILE_PROPERTY);
        } else {
            System.setProperty(PROFILE_PROPERTY, value);
        }
    }

    private static Parameter parameter(Class<?> type) throws NoSuchMethodException {
        Method method = type == MatrixServer.class
                ? ParameterFixtures.class.getDeclaredMethod("matrixServer", MatrixServer.class)
                : ParameterFixtures.class.getDeclaredMethod("other", String.class);
        return method.getParameters()[0];
    }

    private static ParameterContext parameter(Parameter parameter) {
        return (ParameterContext) Proxy.newProxyInstance(ParameterContext.class.getClassLoader(),
                new Class<?>[] { ParameterContext.class }, (proxy, method, args) -> switch (method.getName()) {
                case "getParameter" -> parameter;
                case "getIndex" -> 0;
                case "isAnnotated" -> false;
                case "findAnnotation" -> Optional.empty();
                case "findRepeatableAnnotations" -> List.of();
                default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static ExtensionContext context(Class<?> testClass) {
        Map<Object, Object> values = new HashMap<>();
        ExtensionContext.Store store = (ExtensionContext.Store) Proxy.newProxyInstance(
                ExtensionContext.Store.class.getClassLoader(), new Class<?>[] { ExtensionContext.Store.class },
                (proxy, method, args) -> switch (method.getName()) {
                case "put" -> {
                    values.put(args[0], args[1]);
                    yield null;
                }
                case "get" -> {
                    Object value = values.get(args[0]);
                    yield args.length == 2 && value != null ? ((Class<?>) args[1]).cast(value) : value;
                }
                case "remove" -> {
                    Object value = values.remove(args[0]);
                    yield args.length == 2 && value != null ? ((Class<?>) args[1]).cast(value) : value;
                }
                case "close" -> null;
                default -> throw new UnsupportedOperationException(method.getName());
                });
        return (ExtensionContext) Proxy.newProxyInstance(ExtensionContext.class.getClassLoader(),
                new Class<?>[] { ExtensionContext.class }, (proxy, method, args) -> switch (method.getName()) {
                case "getTestClass" -> Optional.of(testClass);
                case "getRequiredTestClass" -> testClass;
                case "getStore" -> store;
                case "getElement" -> Optional.of(testClass);
                case "getParent" -> Optional.empty();
                case "getRoot" -> proxy;
                case "getUniqueId" -> "test-id";
                case "getDisplayName" -> testClass.getSimpleName();
                case "getTags" -> Set.of();
                case "getTestMethod", "getTestInstance", "getTestInstances", "getTestInstanceLifecycle",
                        "getExecutionException", "getConfigurationParameters", "getExecutionMode",
                        "getExecutableInvoker" ->
                    Optional.empty();
                case "getChildren" -> Set.of();
                case "publishReportEntry" -> null;
                default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    @EnableMatrix(image = "matrixdotorg/synapse:v1.164.1", rateLimits = {
            @EnableMatrix.RateLimit(name = EnableMatrix.RateLimitName.MESSAGE, perSecond = 0.5) }, applicationServices = {
                    @EnableMatrix.ApplicationService(id = "bridge", asToken = "as-token", hsToken = "hs-token", senderLocalpart = "bridgebot", users = {
                            @EnableMatrix.Namespace(regex = "^@bridge_.*:localhost$", exclusive = true) }, rateLimited = false) })
    private static final class EnabledTest {
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    @EnableMatrix(image = "matrixdotorg/synapse:v1.164.1", userRegistration = true)
    private @interface ComposedMatrix {
    }

    @ComposedMatrix
    private static final class ComposedTest {
    }

    private static final class ParameterFixtures {
        @SuppressWarnings({ "unused", "java:S1172" })
        void matrixServer(MatrixServer server) {
            throw new UnsupportedOperationException("Reflection fixture only");
        }

        @SuppressWarnings({ "unused", "java:S1172" })
        void other(String ignored) {
            throw new UnsupportedOperationException("Reflection fixture only");
        }
    }

    @EnableMatrix(image = "matrixdotorg/synapse:v1.164.1", enabled = false)
    private static final class DisabledTest {
    }

    private static final class UnannotatedTest {
    }

    private static final class FakeServer implements MatrixServer {
        @Override
        public URI baseUri() {
            return URI.create("http://localhost");
        }

        @Override
        public String image() {
            return "matrixdotorg/synapse:v1.164.1";
        }

        @Override
        public String username() {
            return "@user:localhost";
        }

        @Override
        public String password() {
            return "password";
        }

        @Override
        public boolean testUserAdmin() {
            return false;
        }

        @Override
        public boolean adminsOnlyInvitations() {
            return false;
        }

        @Override
        public List<ApplicationServiceRegistration> applicationServices() {
            return List.of();
        }

        @Override
        public ApplicationServiceRegistration applicationService(String id) {
            throw new IllegalArgumentException(id);
        }
    }
}
