package io.github.fherbreteau.matrix_client.test.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.parallel.ResourceLock;

import io.github.fherbreteau.matrix_client.test.MatrixServer;
import io.github.fherbreteau.matrix_client.test.MatrixServerConfiguration;

@Timeout(30)
@ResourceLock("MatrixServerRegistry")
class MatrixServerRegistryTest {
    private static final MatrixServerConfiguration CONFIGURATION = new MatrixServerConfiguration(
            "matrixdotorg/synapse:v1.164.1", false, false, true, Map.of(), false, false, "user", "password", List.of());
    private static final MatrixServerConfiguration OTHER_CONFIGURATION = new MatrixServerConfiguration(
            "matrixdotorg/synapse:v1.164.1", false, false, true, Map.of(), false, false, "other", "password",
            List.of());
    private static final MatrixServerConfiguration REGISTERED_CONFIGURATION = new MatrixServerConfiguration(
            "matrixdotorg/synapse:v1.164.1", false, false, true, Map.of(), false, false, "ready", "password",
            List.of());
    private static final String SHUTTING_DOWN = "Matrix server registry is shutting down";

    @AfterEach
    void cleanUpRegistry() {
        MatrixServerRegistry.closeAll();
        MatrixServerRegistry.resetServerFactoryForTesting();
    }

    @Test
    void failsWhenConfigurationHasNoStartedServer() {
        assertThatIllegalStateException().isThrownBy(() -> MatrixServerRegistry.get(CONFIGURATION))
                .withMessage("Matrix server was not started for this configuration");
    }

    @Test
    void reusesOneServerForEqualConfigurationsAndClosesAtSessionEnd() {
        AtomicInteger factoryCalls = new AtomicInteger();
        AtomicInteger closeCalls = new AtomicInteger();
        RegistryTestServer server = new RegistryTestServer(closeCalls, false);
        MatrixServerRegistry.setServerFactoryForTesting(configuration -> {
            factoryCalls.incrementAndGet();
            return server;
        });

        assertThat(MatrixServerRegistry.acquire(CONFIGURATION)).isSameAs(server);
        assertThat(MatrixServerRegistry.acquire(CONFIGURATION)).isSameAs(server);
        assertThat(MatrixServerRegistry.get(CONFIGURATION)).isSameAs(server);
        assertThat(factoryCalls).hasValue(1);

        MatrixServerRegistry.closeAll();

        assertThat(closeCalls).hasValue(1);
        assertThatIllegalStateException().isThrownBy(() -> MatrixServerRegistry.get(CONFIGURATION));
    }

    @Test
    void attemptsToCloseEveryServerAndAggregatesCloseFailures() {
        AtomicInteger closeCalls = new AtomicInteger();
        MatrixServerConfiguration otherConfiguration = new MatrixServerConfiguration("matrixdotorg/synapse:v1.164.1",
                false, false, true, Map.of(), false, false, "other", "password", List.of());
        MatrixServerRegistry.setServerFactoryForTesting(
                configuration -> new RegistryTestServer(closeCalls, configuration.equals(CONFIGURATION)));
        MatrixServerRegistry.acquire(CONFIGURATION);
        MatrixServerRegistry.acquire(otherConfiguration);

        assertThatIllegalStateException().isThrownBy(MatrixServerRegistry::closeAll)
                .withMessage("Unable to close a Matrix test server").havingCause()
                .isInstanceOf(IllegalStateException.class).withMessage("synthetic close failure");
        assertThat(closeCalls).hasValue(2);
        assertThatIllegalStateException().isThrownBy(() -> MatrixServerRegistry.get(CONFIGURATION));
    }

    @Test
    void drainsInProgressAcquisitionsOfDistinctConfigurationsBeforeClosing() throws Exception {
        AtomicInteger readyCloses = new AtomicInteger();
        AtomicInteger firstCloses = new AtomicInteger();
        AtomicInteger secondCloses = new AtomicInteger();
        CountDownLatch bothCreating = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);
        MatrixServerRegistry.setServerFactoryForTesting(configuration -> {
            if (configuration.equals(REGISTERED_CONFIGURATION)) {
                return new RegistryTestServer(readyCloses, false);
            }
            bothCreating.countDown();
            await(release);
            return new RegistryTestServer(configuration.equals(CONFIGURATION) ? firstCloses : secondCloses, false);
        });
        MatrixServerRegistry.acquire(REGISTERED_CONFIGURATION);

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = executor.submit(() -> MatrixServerRegistry.acquire(CONFIGURATION));
            var second = executor.submit(() -> MatrixServerRegistry.acquire(OTHER_CONFIGURATION));
            await(bothCreating);
            var shutdown = executor.submit(MatrixServerRegistry::closeAll);
            awaitRejection();

            assertThat(shutdown.isDone()).isFalse();
            assertThat(readyCloses).hasValue(0);
            release.countDown();

            shutdown.get();
            assertThatThrownBy(first::get).cause().isInstanceOf(IllegalStateException.class).hasMessage(SHUTTING_DOWN);
            assertThatThrownBy(second::get).cause().isInstanceOf(IllegalStateException.class).hasMessage(SHUTTING_DOWN);
        } finally {
            release.countDown();
        }

        assertThat(readyCloses).hasValue(1);
        assertThat(firstCloses).hasValue(1);
        assertThat(secondCloses).hasValue(1);
        assertThatIllegalStateException().isThrownBy(() -> MatrixServerRegistry.get(CONFIGURATION));
        assertThatIllegalStateException().isThrownBy(() -> MatrixServerRegistry.get(OTHER_CONFIGURATION));
    }

    @Test
    void rejectsAcquisitionWhileServersCloseAndReopensAfterwards() throws Exception {
        AtomicInteger factoryCalls = new AtomicInteger();
        AtomicInteger closeCalls = new AtomicInteger();
        CountDownLatch closeStarted = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        MatrixServerRegistry.setServerFactoryForTesting(configuration -> {
            factoryCalls.incrementAndGet();
            return new RegistryTestServer(closeCalls, false) {
                @Override
                public void close() {
                    super.close();
                    closeStarted.countDown();
                    await(release);
                }
            };
        });
        MatrixServer first = MatrixServerRegistry.acquire(CONFIGURATION);

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var shutdown = executor.submit(MatrixServerRegistry::closeAll);
            await(closeStarted);

            assertThatIllegalStateException().isThrownBy(() -> MatrixServerRegistry.acquire(OTHER_CONFIGURATION))
                    .withMessage(SHUTTING_DOWN);
            release.countDown();
            shutdown.get();
        } finally {
            release.countDown();
        }

        assertThat(factoryCalls).hasValue(1);
        assertThat(MatrixServerRegistry.acquire(CONFIGURATION)).isNotSameAs(first);
        assertThat(factoryCalls).hasValue(2);
        assertThat(closeCalls).hasValue(1);
    }

    @Test
    void concurrentAcquisitionsOfOneConfigurationShareASingleServer() throws InterruptedException {
        AtomicInteger factoryCalls = new AtomicInteger();
        RegistryTestServer server = new RegistryTestServer(new AtomicInteger(), false);

        List<CompletableFuture<MatrixServer>> results = acquireTwiceWhileCreating(() -> {
            factoryCalls.incrementAndGet();
            return server;
        });

        assertThat(results).hasSize(2).allSatisfy(result -> assertThat(result.join()).isSameAs(server));
        assertThat(factoryCalls).hasValue(1);
    }

    @Test
    void propagatesACreationExceptionToEveryWaitingAcquisition() throws InterruptedException {
        IllegalStateException failure = new IllegalStateException("synthetic creation failure");

        List<CompletableFuture<MatrixServer>> results = acquireTwiceWhileCreating(() -> {
            throw failure;
        });

        assertThat(results).hasSize(2).allSatisfy(result -> assertThatThrownBy(result::join).cause().isSameAs(failure));
        assertThatIllegalStateException().isThrownBy(() -> MatrixServerRegistry.get(CONFIGURATION));
    }

    @Test
    void propagatesACreationErrorToEveryWaitingAcquisition() throws InterruptedException {
        AssertionError failure = new AssertionError("synthetic creation error");

        List<CompletableFuture<MatrixServer>> results = acquireTwiceWhileCreating(() -> {
            throw failure;
        });

        assertThat(results).hasSize(2).allSatisfy(result -> assertThatThrownBy(result::join).cause().isSameAs(failure));
        assertThatIllegalStateException().isThrownBy(() -> MatrixServerRegistry.get(CONFIGURATION));
    }

    @Test
    void closesRemainingServersWhenOneThrowsAnErrorOnClose() {
        AtomicInteger closeCalls = new AtomicInteger();
        AssertionError failure = new AssertionError("synthetic close error");
        MatrixServerRegistry.setServerFactoryForTesting(configuration -> new RegistryTestServer(closeCalls, false) {
            @Override
            public void close() {
                super.close();
                throw failure;
            }
        });
        MatrixServerRegistry.acquire(CONFIGURATION);
        MatrixServerRegistry.acquire(OTHER_CONFIGURATION);

        assertThatIllegalStateException().isThrownBy(MatrixServerRegistry::closeAll)
                .withMessage("Unable to close a Matrix test server").withCause(failure);
        assertThat(closeCalls).hasValue(2);
    }

    @Test
    void doesNotRegisterAServerWhoseCreationFailed() {
        AtomicInteger closeCalls = new AtomicInteger();
        MatrixServerRegistry.setServerFactoryForTesting(configuration -> {
            throw new IllegalStateException("synthetic creation failure");
        });
        assertThatIllegalStateException().isThrownBy(() -> MatrixServerRegistry.acquire(CONFIGURATION))
                .withMessage("synthetic creation failure");
        assertThatIllegalStateException().isThrownBy(() -> MatrixServerRegistry.get(CONFIGURATION));

        MatrixServerRegistry.setServerFactoryForTesting(configuration -> new RegistryTestServer(closeCalls, false));

        assertThat(MatrixServerRegistry.acquire(CONFIGURATION)).isNotNull();
    }

    // Releases the creation only once the second acquisition is waiting for the first one.
    private static List<CompletableFuture<MatrixServer>> acquireTwiceWhileCreating(
            Supplier<RegistryTestServer> creation) throws InterruptedException {
        CountDownLatch creating = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        MatrixServerRegistry.setServerFactoryForTesting(configuration -> {
            creating.countDown();
            await(release);
            return creation.get();
        });
        CompletableFuture<MatrixServer> first = new CompletableFuture<>();
        CompletableFuture<MatrixServer> second = new CompletableFuture<>();
        Thread creator = Thread.ofPlatform().start(() -> acquireInto(first));
        await(creating);
        Thread waiter = Thread.ofPlatform().start(() -> acquireInto(second));
        try {
            long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
            while (waiter.getState() != Thread.State.WAITING) {
                assertThat(System.nanoTime()).isLessThan(deadline);
                Thread.onSpinWait();
            }
        } finally {
            release.countDown();
        }
        creator.join();
        waiter.join();
        return List.of(first, second);
    }

    private static void acquireInto(CompletableFuture<MatrixServer> result) {
        try {
            result.complete(MatrixServerRegistry.acquire(CONFIGURATION));
        } catch (RuntimeException | Error e) {
            result.completeExceptionally(e);
        }
    }

    // An already registered configuration is returned until the shutdown starts.
    private static void awaitRejection() {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            try {
                MatrixServerRegistry.acquire(REGISTERED_CONFIGURATION);
            } catch (IllegalStateException e) {
                assertThat(e).hasMessage(SHUTTING_DOWN);
                return;
            }
            Thread.onSpinWait();
        }
        throw new AssertionError("Registry shutdown did not start");
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(10, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }
}
