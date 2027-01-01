package io.github.fherbreteau.matrix_client.test.internal;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.containers.wait.strategy.WaitStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testcontainers.utility.MountableFile;

import io.github.fherbreteau.matrix_client.test.ApplicationServiceRegistration;
import io.github.fherbreteau.matrix_client.test.EnableMatrix;
import io.github.fherbreteau.matrix_client.test.MatrixServerConfiguration;

final class SynapseContainer implements MatrixServerRegistry.ManagedServer {
    private static final Logger LOGGER = LoggerFactory.getLogger(SynapseContainer.class);
    private static final int HTTP_PORT = 8008;
    private static final Pattern JSON_NONCE = Pattern.compile("\\\"nonce\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"");
    private static final String INVALID_CONFIG_MESSAGE = "Unable to create Synapse configuration";
    private static final String CLEANUP_FAILURE_MESSAGE = "Unable to delete temporary Synapse configuration";
    private static final String USER_CREATION_FAILURE_MESSAGE = "Unable to create test user";
    private static final String NONCE_FAILURE_MESSAGE = "Unable to obtain Synapse registration nonce";
    private static final String YAML_EXTENSION = ".yaml";
    private final MatrixServerConfiguration configuration;
    private final Path dataDirectory;
    @SuppressWarnings("java:S2095")
    private final ContainerController container;
    private final String username;
    private final String password;
    private final String registrationSharedSecret;

    @FunctionalInterface
    interface ConfigurationDirectoryFactory {
        Path create(MatrixServerConfiguration configuration, String registrationSharedSecret);
    }

    interface ContainerFactory {
        ContainerController create(String image);
    }

    interface ContainerController extends AutoCloseable {
        ContainerController withEnv(String name, String value);

        ContainerController withFile(Path hostPath, String containerPath);

        ContainerController exposePort(int port);

        ContainerController withLogConsumer(Slf4jLogConsumer logConsumer);

        ContainerController waitingFor(WaitStrategy strategy);

        void start();

        String host();

        int mappedPort(int port);

        void stop();

        @Override
        void close();
    }

    static final class TestcontainersController implements ContainerController {
        @SuppressWarnings("java:S2095")
        private final GenericContainer<?> delegate;

        TestcontainersController(String image) {
            this(new GenericContainer<>(image));
        }

        TestcontainersController(GenericContainer<?> delegate) {
            this.delegate = delegate;
        }

        @Override
        public ContainerController withEnv(String name, String value) {
            delegate.withEnv(name, value);
            return this;
        }

        @Override
        public ContainerController withFile(Path hostPath, String containerPath) {
            delegate.withCopyFileToContainer(MountableFile.forHostPath(hostPath), containerPath);
            return this;
        }

        @Override
        public ContainerController exposePort(int port) {
            delegate.withExposedPorts(port);
            return this;
        }

        @Override
        public ContainerController withLogConsumer(Slf4jLogConsumer logConsumer) {
            delegate.withLogConsumer(logConsumer);
            return this;
        }

        @Override
        public ContainerController waitingFor(WaitStrategy strategy) {
            delegate.waitingFor(strategy);
            return this;
        }

        @Override
        public void start() {
            delegate.start();
        }

        @Override
        public String host() {
            return delegate.getHost();
        }

        @Override
        public int mappedPort(int port) {
            return delegate.getMappedPort(port);
        }

        @Override
        public void stop() {
            delegate.stop();
        }

        @Override
        public void close() {
            delegate.close();
        }
    }

    @FunctionalInterface
    interface HttpClientFactory {
        HttpClient create();
    }

    private record TestFactories(ConfigurationDirectoryFactory configurationDirectoryFactory,
            ContainerFactory containerFactory, HttpClientFactory httpClientFactory) {
    }

    private static final TestFactories DEFAULT_FACTORIES = new TestFactories(
            SynapseContainer::createConfigurationDirectory, TestcontainersController::new, HttpClient::newHttpClient);
    private static final AtomicReference<TestFactories> TEST_FACTORIES = new AtomicReference<>(DEFAULT_FACTORIES);

    static void setFactoriesForTesting(ConfigurationDirectoryFactory configurationFactory,
            ContainerFactory testContainerFactory, HttpClientFactory testHttpClientFactory) {
        TEST_FACTORIES.set(new TestFactories(configurationFactory, testContainerFactory, testHttpClientFactory));
    }

    static void resetFactoriesForTesting() {
        TEST_FACTORIES.set(DEFAULT_FACTORIES);
    }

    static String nonceFrom(String responseBody) {
        Matcher nonceMatcher = JSON_NONCE.matcher(responseBody);
        if (!nonceMatcher.find()) {
            throw new IllegalStateException("Synapse registration endpoint returned no nonce");
        }
        return nonceMatcher.group(1);
    }

    @SuppressWarnings({ "java:S2095", "java:S1181" })
    SynapseContainer(MatrixServerConfiguration configuration) {
        this.configuration = configuration;
        registrationSharedSecret = UUID.randomUUID().toString() + UUID.randomUUID();
        TestFactories factories = TEST_FACTORIES.get();
        dataDirectory = factories.configurationDirectoryFactory().create(configuration, registrationSharedSecret);
        ContainerController created = null;
        try {
            username = resolveUsername(configuration);
            password = resolvePassword(configuration);
            created = factories.containerFactory().create(configuration.image());
            container = configure(created);
            container.start();
            createTestUser();
        } catch (RuntimeException | Error e) {
            cleanUpFailedConstruction(e, created, dataDirectory);
            throw e;
        }
    }

    private ContainerController configure(ContainerController controller) {
        ContainerController synapseContainer = controller.withEnv("SYNAPSE_SERVER_NAME", "localhost")
                .withEnv("SYNAPSE_REPORT_STATS", "no").withEnv("SYNAPSE_CONFIG_DIR", "/data")
                .withEnv("SYNAPSE_CONFIG_PATH", "/data/homeserver" + YAML_EXTENSION)
                .withEnv("SYNAPSE_DATA_DIR", "/data").withEnv("SYNAPSE_MEDIA_STORE_PATH", "/data/media_store")
                .withFile(dataDirectory.resolve("homeserver" + YAML_EXTENSION), "/data/homeserver" + YAML_EXTENSION)
                .exposePort(HTTP_PORT).withLogConsumer(new Slf4jLogConsumer(LOGGER));
        for (int index = 0; index < configuration.applicationServices().size(); index++) {
            synapseContainer.withFile(dataDirectory.resolve("appservice-" + index + YAML_EXTENSION),
                    "/data/appservice-" + index + YAML_EXTENSION);
        }
        synapseContainer.waitingFor(Wait.forHttp("/_matrix/client/versions").forPort(HTTP_PORT).forStatusCode(200)
                .withStartupTimeout(Duration.ofMinutes(3)));
        return synapseContainer;
    }

    @SuppressWarnings("java:S1181")
    private static void cleanUpFailedConstruction(Throwable failure, ContainerController container, Path directory) {
        if (container != null) {
            try {
                container.close();
            } catch (RuntimeException | Error closeFailure) {
                failure.addSuppressed(closeFailure);
            }
        }
        deleteDirectorySuppressing(failure, directory);
    }

    private static void deleteDirectorySuppressing(Throwable failure, Path directory) {
        try {
            deleteDirectory(directory);
        } catch (RuntimeException deleteFailure) {
            failure.addSuppressed(deleteFailure);
        }
    }

    private static String resolveUsername(MatrixServerConfiguration config) {
        return "@" + config.testUserLocalpart() + ":localhost";
    }

    private static String resolvePassword(MatrixServerConfiguration config) {
        return config.testUserPassword();
    }

    private void createTestUser() {
        String localpart = username.substring(1, username.indexOf(':'));
        try {
            HttpClient client = TEST_FACTORIES.get().httpClientFactory().create();
            HttpRequest nonceRequest = HttpRequest.newBuilder(baseUri().resolve("/_synapse/admin/v1/register")).GET()
                    .build();
            HttpResponse<String> nonceResponse = send(client, nonceRequest);
            if (nonceResponse.statusCode() != 200) {
                throw new IllegalStateException(
                        NONCE_FAILURE_MESSAGE + ": HTTP " + nonceResponse.statusCode() + " " + nonceResponse.body());
            }
            String nonce = nonceFrom(nonceResponse.body());
            String mac = registrationMac(nonce, localpart, password, configuration.testUserAdmin());
            String body = "{\"nonce\":\"" + jsonString(nonce) + "\",\"username\":\"" + jsonString(localpart)
                    + "\",\"password\":\"" + jsonString(password) + "\",\"admin\":" + configuration.testUserAdmin()
                    + ",\"mac\":\"" + mac + "\"}";
            HttpRequest registrationRequest = HttpRequest.newBuilder(baseUri().resolve("/_synapse/admin/v1/register"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build();
            HttpResponse<String> response = send(client, registrationRequest);
            if (response.statusCode() != 200) {
                throw new IllegalStateException(
                        USER_CREATION_FAILURE_MESSAGE + ": HTTP " + response.statusCode() + " " + response.body());
            }
        } catch (IOException e) {
            throw new IllegalStateException(USER_CREATION_FAILURE_MESSAGE, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while creating test user", e);
        }
    }

    private static HttpResponse<String> send(HttpClient client, HttpRequest request)
            throws IOException, InterruptedException {
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @SuppressWarnings("java:S4790")
    private String registrationMac(String nonce, String localpart, String userPassword, boolean admin) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(registrationSharedSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA1"));
            String signedData = nonce + "\0" + localpart + "\0" + userPassword + "\0" + (admin ? "admin" : "notadmin");
            return HexFormat.of().formatHex(mac.doFinal(signedData.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to sign Synapse registration request", e);
        }
    }

    private static String jsonString(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    static void deleteDirectory(Path directory) {
        if (!Files.exists(directory)) {
            return;
        }
        try (var paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException e) {
                    throw new IllegalStateException(CLEANUP_FAILURE_MESSAGE, e);
                }
            });
        } catch (IOException e) {
            throw new IllegalStateException(CLEANUP_FAILURE_MESSAGE, e);
        }
    }

    private static void appendRateLimits(StringBuilder yaml,
            Map<EnableMatrix.RateLimitName, MatrixServerConfiguration.RateLimitSettings> rateLimits) {
        Map<String, Object> root = new LinkedHashMap<>();
        for (Map.Entry<EnableMatrix.RateLimitName, MatrixServerConfiguration.RateLimitSettings> entry : rateLimits
                .entrySet()) {
            insertRateLimit(root, entry.getKey().yamlKey().split("\\."), 0, entry.getValue());
        }
        appendMap(yaml, root, 0);
    }

    @SuppressWarnings("unchecked")
    private static void insertRateLimit(Map<String, Object> target, String[] path, int index,
            MatrixServerConfiguration.RateLimitSettings settings) {
        if (index == path.length - 1) {
            Map<String, Object> values = new LinkedHashMap<>();
            if (settings.perSecond() != null) {
                values.put("per_second", settings.perSecond());
            }
            if (settings.burstCount() != null) {
                values.put("burst_count", settings.burstCount());
            }
            Object existing = target.putIfAbsent(path[index], values);
            if (existing != null) {
                throw new IllegalArgumentException("Conflicting rate-limit configuration path: " + path[index]);
            }
            return;
        }
        Object existing = target.get(path[index]);
        if (existing == null) {
            Map<String, Object> child = new LinkedHashMap<>();
            target.put(path[index], child);
            insertRateLimit(child, path, index + 1, settings);
            return;
        }
        if (!(existing instanceof Map<?, ?>)) {
            throw new IllegalArgumentException("Conflicting rate-limit configuration path: " + path[index]);
        }
        Map<String, Object> child = (Map<String, Object>) existing;
        insertRateLimit(child, path, index + 1, settings);
    }

    @SuppressWarnings("unchecked")
    private static void appendMap(StringBuilder yaml, Map<String, Object> map, int depth) {
        String indent = "  ".repeat(depth);
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            yaml.append(indent).append(entry.getKey()).append(':');
            if (entry.getValue() instanceof Map<?, ?> nested && !nested.isEmpty()) {
                yaml.append('\n');
                appendMap(yaml, (Map<String, Object>) nested, depth + 1);
            } else if (entry.getValue() instanceof Map<?, ?>) {
                yaml.append(" {}\n");
            } else {
                yaml.append(' ').append(entry.getValue()).append('\n');
            }
        }
    }

    private static String registrationYaml(ApplicationServiceRegistration registration) {
        StringBuilder yaml = new StringBuilder().append("id: ").append(yamlString(registration.id())).append('\n')
                .append("as_token: ").append(yamlString(registration.asToken())).append('\n').append("hs_token: ")
                .append(yamlString(registration.hsToken())).append('\n').append("sender_localpart: ")
                .append(yamlString(registration.senderLocalpart())).append('\n').append("rate_limited: ")
                .append(registration.rateLimited()).append('\n').append("url: null\n").append("namespaces:\n");
        appendNamespaces(yaml, "users", registration.users());
        appendNamespaces(yaml, "rooms", registration.rooms());
        appendNamespaces(yaml, "aliases", registration.aliases());
        return yaml.toString();
    }

    private static void appendNamespaces(StringBuilder yaml, String name,
            List<ApplicationServiceRegistration.Namespace> namespaces) {
        yaml.append("  ").append(name).append(":");
        if (namespaces.isEmpty()) {
            yaml.append(" []\n");
            return;
        }
        yaml.append('\n');
        for (ApplicationServiceRegistration.Namespace namespace : namespaces) {
            yaml.append("    - exclusive: ").append(namespace.exclusive()).append('\n').append("      regex: ")
                    .append(yamlString(namespace.regex())).append('\n');
        }
    }

    private static String yamlString(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    @SuppressWarnings("java:S1181")
    static Path createConfigurationDirectory(MatrixServerConfiguration config, String registrationSharedSecret) {
        Path directory;
        try {
            directory = Files.createTempDirectory(Path.of(System.getProperty("java.io.tmpdir")),
                    "matrix-test-synapse-");
        } catch (IOException e) {
            throw new IllegalStateException(INVALID_CONFIG_MESSAGE, e);
        }
        try {
            writeConfiguration(directory, config, registrationSharedSecret);
            return directory;
        } catch (IOException e) {
            IllegalStateException failure = new IllegalStateException(INVALID_CONFIG_MESSAGE, e);
            deleteDirectorySuppressing(failure, directory);
            throw failure;
        } catch (RuntimeException | Error e) {
            deleteDirectorySuppressing(e, directory);
            throw e;
        }
    }

    private static void writeConfiguration(Path directory, MatrixServerConfiguration config,
            String registrationSharedSecret) throws IOException {
        StringBuilder yaml = new StringBuilder().append("server_name: localhost\n").append("report_stats: false\n")
                .append("public_baseurl: http://localhost:8008/\n")
                .append("database:\n  name: sqlite3\n  args:\n    database: /tmp/homeserver.db\n")
                .append("media_store_path: /tmp/media_store\n").append("uploads_path: /tmp/uploads\n")
                .append("signing_key_path: /tmp/localhost.signing.key\n").append("registration_shared_secret: ")
                .append(yamlString(registrationSharedSecret)).append('\n').append("enable_registration: ")
                .append(config.userRegistration()).append('\n')
                // Synapse refuses to start with open registration unless the lack of verification is explicit.
                .append("enable_registration_without_verification: ").append(config.userRegistration()).append('\n')
                .append("refreshable_access_token_lifetime: ").append(config.refreshTokens() ? "1h" : "null")
                .append('\n').append("enable_media_repo: ").append(config.mediaRepository()).append('\n')
                .append("block_non_admin_invites: ").append(config.adminsOnlyInvitations()).append('\n');
        appendRateLimits(yaml, config.rateLimits());
        if (config.applicationServices().isEmpty()) {
            yaml.append("app_service_config_files: []\n");
        } else {
            yaml.append("app_service_config_files:\n");
        }
        for (int index = 0; index < config.applicationServices().size(); index++) {
            ApplicationServiceRegistration registration = config.applicationServices().get(index);
            Path registrationPath = directory.resolve("appservice-" + index + YAML_EXTENSION);
            Files.writeString(registrationPath, registrationYaml(registration), StandardCharsets.UTF_8);
            yaml.append("  - /data/appservice-").append(index).append(YAML_EXTENSION).append('\n');
        }
        yaml.append(
                "listeners:\n  - port: 8008\n    tls: false\n    type: http\n    x_forwarded: true\n    resources:\n      - names: [client, federation]\n        compress: false\n");
        Files.writeString(directory.resolve("homeserver" + YAML_EXTENSION), yaml, StandardCharsets.UTF_8);
    }

    @Override
    public URI baseUri() {
        return URI.create("http://%s:%d".formatted(container.host(), container.mappedPort(HTTP_PORT)));
    }

    @Override
    public String image() {
        return configuration.image();
    }

    @Override
    public String username() {
        return username;
    }

    @Override
    public String password() {
        return password;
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
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown application-service ID: " + id));
    }

    @Override
    public void close() {
        try {
            container.stop();
        } finally {
            deleteDirectory(dataDirectory);
        }
    }
}
