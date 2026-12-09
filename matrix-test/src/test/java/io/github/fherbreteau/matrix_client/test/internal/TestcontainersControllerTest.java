package io.github.fherbreteau.matrix_client.test.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.output.OutputFrame;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.containers.wait.strategy.WaitStrategy;
import org.testcontainers.utility.MountableFile;

class TestcontainersControllerTest {
    @Test
    void delegatesContainerConfigurationLifecycleAndAccessors() {
        RecordingContainer delegate = new RecordingContainer();
        SynapseContainer.TestcontainersController controller = new SynapseContainer.TestcontainersController(delegate);
        Slf4jLogConsumer logConsumer = new Slf4jLogConsumer(LoggerFactory.getLogger("test"));
        WaitStrategy waitStrategy = Wait.forListeningPort();

        controller.withEnv("ENV_NAME", "value").withFile(Path.of("fixture.yaml"), "/data/fixture.yaml").exposePort(8008)
                .withLogConsumer(logConsumer).waitingFor(waitStrategy);
        controller.start();

        assertThat(controller.host()).isEqualTo("test-host");
        assertThat(controller.mappedPort(8008)).isEqualTo(18008);
        controller.stop();
        controller.close();

        assertThat(delegate.calls).containsExactly("env:ENV_NAME=value", "file:/data/fixture.yaml", "port:8008", "logs",
                "wait", "start", "host", "mapped:8008", "stop", "close");
    }

    private static final class RecordingContainer extends GenericContainer<RecordingContainer> {
        private final List<String> calls = new ArrayList<>();

        RecordingContainer() {
            super("matrixdotorg/synapse:v1.164.1");
        }

        @Override
        public RecordingContainer withEnv(String name, String value) {
            calls.add("env:" + name + "=" + value);
            return this;
        }

        @Override
        public RecordingContainer withCopyFileToContainer(MountableFile file, String containerPath) {
            calls.add("file:" + containerPath);
            return this;
        }

        @Override
        public RecordingContainer withExposedPorts(Integer... ports) {
            for (Integer port : ports) {
                calls.add("port:" + port);
            }
            return this;
        }

        @Override
        public RecordingContainer withLogConsumer(Consumer<OutputFrame> consumer) {
            calls.add("logs");
            return this;
        }

        @Override
        public RecordingContainer waitingFor(WaitStrategy strategy) {
            calls.add("wait");
            return this;
        }

        @Override
        public void start() {
            calls.add("start");
        }

        @Override
        public String getHost() {
            calls.add("host");
            return "test-host";
        }

        @Override
        public Integer getMappedPort(int port) {
            calls.add("mapped:" + port);
            return 18008;
        }

        @Override
        public void stop() {
            calls.add("stop");
        }

        @Override
        public void close() {
            calls.add("close");
        }
    }
}
