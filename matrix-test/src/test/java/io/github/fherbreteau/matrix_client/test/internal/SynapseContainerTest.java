package io.github.fherbreteau.matrix_client.test.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.containers.wait.strategy.WaitStrategy;

import io.github.fherbreteau.matrix_client.test.ApplicationServiceRegistration;
import io.github.fherbreteau.matrix_client.test.EnableMatrix;
import io.github.fherbreteau.matrix_client.test.MatrixServerConfiguration;

@ResourceLock("MatrixServerRegistry")
@ResourceLock(Resources.SYSTEM_PROPERTIES)
class SynapseContainerTest {
    private static final String ORIGINAL_INTEGRATION_PROPERTY = System.getProperty("matrix.synapse.integration");
    private static final MatrixServerConfiguration CONFIGURATION = new MatrixServerConfiguration(
            "matrixdotorg/synapse:v1.164.1", false, false, true, Map.of(), false, false, "matrix_test_user",
            "matrix-test-password", List.of());

    @BeforeEach
    void resetFactoriesBeforeEach() {
        SynapseContainer.resetFactoriesForTesting();
        MatrixServerRegistry.resetServerFactoryForTesting();
    }

    @AfterEach
    void restoreFactories() {
        if (ORIGINAL_INTEGRATION_PROPERTY == null) {
            System.clearProperty("matrix.synapse.integration");
        } else {
            System.setProperty("matrix.synapse.integration", ORIGINAL_INTEGRATION_PROPERTY);
        }
        MatrixServerRegistry.closeAll();
        MatrixServerRegistry.resetServerFactoryForTesting();
        SynapseContainer.resetFactoriesForTesting();
    }

    @Test
    void reusesServerForTheSameConfiguration() {
        AtomicInteger createCount = new AtomicInteger();
        FakeServer server = new FakeServer();
        MatrixServerRegistry.setServerFactoryForTesting(configuration -> {
            createCount.incrementAndGet();
            return server;
        });

        var first = MatrixServerRegistry.acquire(CONFIGURATION);
        var second = MatrixServerRegistry.acquire(CONFIGURATION);

        assertThat(first).isSameAs(server);
        assertThat(second).isSameAs(server);
        assertThat(createCount).hasValue(1);
    }

    @Test
    void rejectsLookupForUnstartedConfiguration() {
        MatrixServerRegistry.closeAll();
        assertThatThrownBy(() -> MatrixServerRegistry.get(CONFIGURATION)).isInstanceOf(IllegalStateException.class)
                .hasMessage("Matrix server was not started for this configuration");
    }

    @Test
    void reportsCloseFailureButStillAttemptsEveryServer() {
        AtomicInteger closeCount = new AtomicInteger();
        MatrixServerConfiguration anotherConfiguration = new MatrixServerConfiguration("matrixdotorg/synapse:v1.164.1",
                false, false, true, Map.of(), true, false, "another_user", "another-password", List.of());
        MatrixServerRegistry.setServerFactoryForTesting(configuration -> new CloseTrackingContainer(configuration,
                closeCount, configuration.equals(CONFIGURATION)));
        MatrixServerRegistry.acquire(CONFIGURATION);
        MatrixServerRegistry.acquire(anotherConfiguration);

        assertThatThrownBy(MatrixServerRegistry::closeAll).isInstanceOf(IllegalStateException.class)
                .hasMessage("Unable to close a Matrix test server").hasCauseInstanceOf(IllegalStateException.class);
        assertThat(closeCount).hasValue(2);
        assertThatThrownBy(() -> MatrixServerRegistry.get(CONFIGURATION)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void parsesRegistrationNonce() {
        assertThat(SynapseContainer.nonceFrom("{\"nonce\":\"abc-123\"}")).isEqualTo("abc-123");
    }

    @Test
    void rejectsRegistrationResponseWithoutNonce() {
        assertThatIllegalStateException().isThrownBy(() -> SynapseContainer.nonceFrom("{}"))
                .withMessage("Synapse registration endpoint returned no nonce");
    }

    @Test
    void createsConfiguredTestUserUsingSignedRegistrationRequest() throws IOException {
        Path configDirectory = newConfigurationDirectory();
        AtomicInteger closeCount = new AtomicInteger();
        FakeHttpClient httpClient = new FakeHttpClient(List.of(new FakeResponse(200, "{\"nonce\":\"test-nonce\"}"),
                new FakeResponse(200, "{\"user_id\":\"@matrix_test_user:localhost\"}")));
        SynapseContainer.setFactoriesForTesting((configuration, secret) -> configDirectory,
                image -> new StartedContainer(closeCount), () -> httpClient);

        SynapseContainer server = new SynapseContainer(CONFIGURATION);

        assertThat(server.username()).isEqualTo("@matrix_test_user:localhost");
        assertThat(httpClient.requests).hasSize(2);
        assertThat(httpClient.requests.get(1).uri().getPath()).isEqualTo("/_synapse/admin/v1/register");
        assertThat(httpClient.requests.get(1).bodyPublisher()).isPresent();

        server.close();
        assertThat(closeCount).hasValue(1);
    }

    @Test
    void writesApplicationServiceRegistrationYamlAndMountsRegistration() throws IOException {
        ApplicationServiceRegistration registration = new ApplicationServiceRegistration("bridge", "as-token",
                "hs-token", "bridgebot",
                List.of(new ApplicationServiceRegistration.Namespace("^@bridge_.*:localhost$", true)), List.of(),
                List.of(), false);
        MatrixServerConfiguration withRegistration = new MatrixServerConfiguration(CONFIGURATION.image(), true, true,
                false,
                Map.of(EnableMatrix.RateLimitName.MESSAGE, new MatrixServerConfiguration.RateLimitSettings(0.5, 12.0)),
                true, true, "matrix_test_user", "matrix-test-password", List.of(registration));
        Path configDirectory = SynapseContainer.createConfigurationDirectory(withRegistration, "test-secret");

        String generatedConfig = Files.readString(configDirectory.resolve("homeserver.yaml"));
        String registrationConfig = Files.readString(configDirectory.resolve("appservice-0.yaml"));
        assertThat(generatedConfig).contains("app_service_config_files:").contains("/data/appservice-0.yaml")
                .contains("enable_registration: true").contains("enable_registration_without_verification: true")
                .contains("enable_media_repo: false").contains("block_non_admin_invites: true")
                .contains("rc_message:\n  per_second: 0.5\n  burst_count: 12.0");
        assertThat(registrationConfig).contains("id: 'bridge'").contains("as_token: 'as-token'")
                .contains("hs_token: 'hs-token'").contains("exclusive: true").contains("^@bridge_.*:localhost$");
        SynapseContainer.deleteDirectory(configDirectory);
    }

    @Test
    void cleansUpContainerAndConfigurationWhenUserCreationHttpFails() throws IOException {
        Path configDirectory = newConfigurationDirectory();
        AtomicInteger closeCount = new AtomicInteger();
        SynapseContainer.setFactoriesForTesting((configuration, secret) -> configDirectory,
                image -> new StartedContainer(closeCount),
                () -> new FakeHttpClient(List.of(new FakeResponse(500, "server error"))));

        assertThatThrownBy(() -> new SynapseContainer(CONFIGURATION)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Unable to obtain Synapse registration nonce");

        assertThat(closeCount).hasValue(1);
        assertThat(Files.exists(configDirectory)).isFalse();
    }

    @Test
    void deletesRegistrationConfigWhenContainerStartupSucceeds() throws IOException {
        Path configDirectory = newConfigurationDirectory();
        AtomicInteger closeCount = new AtomicInteger();
        MatrixServerConfiguration withRegistration = new MatrixServerConfiguration(CONFIGURATION.image(), false, false,
                true,
                Map.of(EnableMatrix.RateLimitName.LOGIN_ADDRESS,
                        new MatrixServerConfiguration.RateLimitSettings(null, 3.0)),
                false, false, "matrix_test_user", "matrix-test-password",
                List.of(new ApplicationServiceRegistration("service", "as-token", "hs-token", "sender",
                        List.of(new ApplicationServiceRegistration.Namespace("^@bot:localhost$", true)), List.of(),
                        List.of(), false)));
        FakeHttpClient httpClient = new FakeHttpClient(
                List.of(new FakeResponse(200, "{\"nonce\":\"nonce\"}"), new FakeResponse(500, "server error")));
        SynapseContainer.setFactoriesForTesting((configuration, secret) -> configDirectory,
                image -> new StartedContainer(closeCount), () -> httpClient);

        assertThatThrownBy(() -> new SynapseContainer(withRegistration)).isInstanceOf(IllegalStateException.class);
        assertThat(Files.exists(configDirectory.resolve("appservice-0.yaml"))).isFalse();
        assertThat(httpClient.requests).hasSize(2);
        assertThat(closeCount).hasValue(1);
    }

    @Test
    void removesTemporaryConfigurationWhenContainerStartupFails() throws IOException {
        Path configDirectory = newConfigurationDirectory();
        AtomicInteger closeCount = new AtomicInteger();
        SynapseContainer.setFactoriesForTesting((configuration, secret) -> configDirectory,
                image -> new FailingContainer(closeCount), HttpClient::newHttpClient);

        assertThatThrownBy(() -> new SynapseContainer(CONFIGURATION)).isInstanceOf(IllegalStateException.class)
                .hasMessage("synthetic startup failure");

        assertThat(closeCount).hasValue(1);
        assertThat(Files.exists(configDirectory)).isFalse();
    }

    @Test
    void removesConfigurationWhenContainerFactoryFails() throws IOException {
        Path configDirectory = newConfigurationDirectory();
        IllegalStateException failure = new IllegalStateException("synthetic factory failure");
        SynapseContainer.setFactoriesForTesting((configuration, secret) -> configDirectory, image -> {
            throw failure;
        }, HttpClient::newHttpClient);

        assertThatThrownBy(() -> new SynapseContainer(CONFIGURATION)).isSameAs(failure).hasNoSuppressedExceptions();
        assertThat(configDirectory).doesNotExist();
    }

    @Test
    void closesContainerAndRemovesConfigurationWhenConfigurationFails() throws IOException {
        Path configDirectory = newConfigurationDirectory();
        AtomicInteger closeCount = new AtomicInteger();
        AssertionError failure = new AssertionError("synthetic configuration failure");
        SynapseContainer.setFactoriesForTesting((configuration, secret) -> configDirectory,
                image -> new StartedContainer(closeCount) {
                    @Override
                    public SynapseContainer.ContainerController exposePort(int port) {
                        throw failure;
                    }
                }, HttpClient::newHttpClient);

        assertThatThrownBy(() -> new SynapseContainer(CONFIGURATION)).isSameAs(failure);
        assertThat(closeCount).hasValue(1);
        assertThat(configDirectory).doesNotExist();
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void suppressesCleanupFailuresOnTheOriginalFailure() throws IOException {
        Path configDirectory = newConfigurationDirectory();
        Path locked = Files.createDirectory(configDirectory.resolve("locked"));
        Files.writeString(locked.resolve("file"), "content");
        Files.setPosixFilePermissions(locked, PosixFilePermissions.fromString("r-x------"));
        IllegalStateException failure = new IllegalStateException("synthetic startup failure");
        IllegalStateException closeFailure = new IllegalStateException("synthetic close failure");
        SynapseContainer.setFactoriesForTesting((configuration, secret) -> configDirectory,
                image -> new StartedContainer(new AtomicInteger()) {
                    @Override
                    public void start() {
                        throw failure;
                    }

                    @Override
                    public void close() {
                        throw closeFailure;
                    }
                }, HttpClient::newHttpClient);

        try {
            assertThatThrownBy(() -> new SynapseContainer(CONFIGURATION)).isSameAs(failure);
            assertThat(failure.getSuppressed()).hasSize(2).contains(closeFailure)
                    .anySatisfy(suppressed -> assertThat(suppressed)
                            .hasMessage("Unable to delete temporary Synapse configuration"));
        } finally {
            Files.setPosixFilePermissions(locked, PosixFilePermissions.fromString("rwx------"));
            SynapseContainer.deleteDirectory(configDirectory);
        }
    }

    @Test
    void removesConfigurationWhenContainerCloseThrowsAnError() throws IOException {
        Path configDirectory = newConfigurationDirectory();
        IllegalStateException failure = new IllegalStateException("synthetic startup failure");
        AssertionError closeFailure = new AssertionError("synthetic close error");
        SynapseContainer.setFactoriesForTesting((configuration, secret) -> configDirectory,
                image -> new StartedContainer(new AtomicInteger()) {
                    @Override
                    public void start() {
                        throw failure;
                    }

                    @Override
                    public void close() {
                        throw closeFailure;
                    }
                }, HttpClient::newHttpClient);

        assertThatThrownBy(() -> new SynapseContainer(CONFIGURATION)).isSameAs(failure)
                .hasSuppressedException(closeFailure);
        assertThat(configDirectory).doesNotExist();
    }

    @Test
    void removesGeneratedDirectoryWhenWritingTheConfigurationFails(@TempDir Path temporaryRoot) {
        Map<EnableMatrix.RateLimitName, MatrixServerConfiguration.RateLimitSettings> rateLimits = new EnumMap<>(
                EnableMatrix.RateLimitName.class);
        rateLimits.put(EnableMatrix.RateLimitName.MESSAGE, null);
        MatrixServerConfiguration invalid = new MatrixServerConfiguration(CONFIGURATION.image(), false, false, true,
                rateLimits, false, false, "matrix_test_user", "matrix-test-password", List.of());
        String originalTemporaryDirectory = System.getProperty("java.io.tmpdir");
        System.setProperty("java.io.tmpdir", temporaryRoot.toString());
        try {
            assertThatThrownBy(() -> SynapseContainer.createConfigurationDirectory(invalid, "test-secret"))
                    .isInstanceOf(NullPointerException.class);
        } finally {
            System.setProperty("java.io.tmpdir", originalTemporaryDirectory);
        }
        assertThat(temporaryRoot).isEmptyDirectory();
    }

    private static final class CloseTrackingContainer implements MatrixServerRegistry.ManagedServer {
        private final MatrixServerConfiguration configuration;
        private final AtomicInteger closeCount;
        private final boolean failOnClose;

        private CloseTrackingContainer(MatrixServerConfiguration configuration, AtomicInteger closeCount,
                boolean failOnClose) {
            this.configuration = configuration;
            this.closeCount = closeCount;
            this.failOnClose = failOnClose;
        }

        @Override
        public URI baseUri() {
            return URI.create("http://localhost");
        }

        @Override
        public String image() {
            return configuration.image();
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
            return configuration.testUserAdmin();
        }

        @Override
        public boolean adminsOnlyInvitations() {
            return configuration.adminsOnlyInvitations();
        }

        @Override
        public List<ApplicationServiceRegistration> applicationServices() {
            return configuration.applicationServices();
        }

        @Override
        public ApplicationServiceRegistration applicationService(String id) {
            return configuration.applicationServices().stream().filter(registration -> registration.id().equals(id))
                    .findFirst().orElseThrow(() -> new IllegalArgumentException(id));
        }

        @Override
        public void close() {
            closeCount.incrementAndGet();
            if (failOnClose) {
                throw new IllegalStateException("synthetic container close failure");
            }
        }
    }

    @SuppressWarnings("unused")
    private static final class FakeServer implements MatrixServerRegistry.ManagedServer {
        private boolean closed;

        @Override
        public URI baseUri() {
            return URI.create("http://localhost");
        }

        @Override
        public String image() {
            return CONFIGURATION.image();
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

        @Override
        public void close() {
            // The registry fixture has no external resource to release.
            closed = true;
        }
    }

    private static Path newConfigurationDirectory() throws IOException {
        Path directory = Files.createTempDirectory("matrix-synapse-test-");
        Files.writeString(directory.resolve("homeserver.yaml"), "server_name: localhost");
        return directory;
    }

    private static final class FakeHttpClient extends HttpClient {
        private final List<HttpResponse<?>> responses;
        private final List<HttpRequest> requests = new ArrayList<>();

        private FakeHttpClient(List<HttpResponse<?>> responses) {
            this.responses = responses;
        }

        @Override
        public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> bodyHandler) {
            requests.add(request);
            @SuppressWarnings("unchecked")
            HttpResponse<T> typedResponse = (HttpResponse<T>) responses.get(requests.size() - 1);
            return typedResponse;
        }

        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request,
                HttpResponse.BodyHandler<T> bodyHandler) {
            throw new UnsupportedOperationException("Async client behavior is not used by these tests");
        }

        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request,
                HttpResponse.BodyHandler<T> bodyHandler, HttpResponse.PushPromiseHandler<T> pushPromiseHandler) {
            throw new UnsupportedOperationException("Async client behavior is not used by these tests");
        }

        @Override
        public Optional<CookieHandler> cookieHandler() {
            return Optional.empty();
        }

        @Override
        public Optional<Duration> connectTimeout() {
            return Optional.empty();
        }

        @Override
        public Redirect followRedirects() {
            return Redirect.NEVER;
        }

        @Override
        public Optional<ProxySelector> proxy() {
            return Optional.empty();
        }

        @Override
        public SSLContext sslContext() {
            throw new UnsupportedOperationException("TLS client behavior is not used by these tests");
        }

        @Override
        public SSLParameters sslParameters() {
            throw new UnsupportedOperationException("TLS client behavior is not used by these tests");
        }

        @Override
        public Optional<Authenticator> authenticator() {
            return Optional.empty();
        }

        @Override
        public Version version() {
            return Version.HTTP_1_1;
        }

        @Override
        public Optional<Executor> executor() {
            return Optional.empty();
        }
    }

    private static class StartedContainer implements SynapseContainer.ContainerController {
        private final AtomicInteger closeCount;

        private StartedContainer(AtomicInteger closeCount) {
            this.closeCount = closeCount;
        }

        @Override
        public SynapseContainer.ContainerController withEnv(String name, String value) {
            return this;
        }

        @Override
        public SynapseContainer.ContainerController withFile(Path hostPath, String containerPath) {
            return this;
        }

        @Override
        public SynapseContainer.ContainerController exposePort(int port) {
            return this;
        }

        @Override
        public SynapseContainer.ContainerController withLogConsumer(Slf4jLogConsumer logConsumer) {
            return this;
        }

        @Override
        public SynapseContainer.ContainerController waitingFor(WaitStrategy strategy) {
            return this;
        }

        @Override
        public void start() {
            // Container lifecycle is simulated; no Docker resource is created.
        }

        @Override
        public String host() {
            return "localhost";
        }

        @Override
        public int mappedPort(int port) {
            return 8008;
        }

        @Override
        public void stop() {
            closeCount.incrementAndGet();
        }

        @Override
        public void close() {
            closeCount.incrementAndGet();
        }
    }

    private static final class FailingContainer implements SynapseContainer.ContainerController {
        private final AtomicInteger closeCount;

        private FailingContainer(AtomicInteger closeCount) {
            this.closeCount = closeCount;
        }

        @Override
        public SynapseContainer.ContainerController withEnv(String name, String value) {
            return this;
        }

        @Override
        public SynapseContainer.ContainerController withFile(Path hostPath, String containerPath) {
            return this;
        }

        @Override
        public SynapseContainer.ContainerController exposePort(int port) {
            return this;
        }

        @Override
        public SynapseContainer.ContainerController withLogConsumer(Slf4jLogConsumer logConsumer) {
            return this;
        }

        @Override
        public SynapseContainer.ContainerController waitingFor(WaitStrategy strategy) {
            return this;
        }

        @Override
        public void start() {
            throw new IllegalStateException("synthetic startup failure");
        }

        @Override
        public String host() {
            return "localhost";
        }

        @Override
        public int mappedPort(int port) {
            return 8008;
        }

        @Override
        public void stop() {
            closeCount.incrementAndGet();
        }

        @Override
        public void close() {
            closeCount.incrementAndGet();
        }
    }
}
