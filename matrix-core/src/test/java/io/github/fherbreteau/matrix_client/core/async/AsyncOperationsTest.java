package io.github.fherbreteau.matrix_client.core.async;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Stream;

import io.github.fherbreteau.matrix_client.core.MediaDownload;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/** Runs every operation in both forms against the same homeserver double. */
class AsyncOperationsTest {

    static List<Method> operations() {
        return AsyncParityTest.blockingOperations().stream().filter(method -> !Surfaces.isAccessor(method))
                .filter(method -> !method.getName().equals("roomId")).toList();
    }

    @TestFactory
    @DisplayName("Both forms send the same requests and give the same result")
    Stream<DynamicTest> sameResultOnSuccess() {
        return forEachOperation(method -> assertSameBehaviour(method, 200));
    }

    @TestFactory
    @DisplayName("Both forms fail with the same exception type when the homeserver answers an error")
    Stream<DynamicTest> sameFailureOnError() {
        return forEachOperation(method -> assertSameBehaviour(method, 400));
    }

    @TestFactory
    @DisplayName("Cancelling the future cancels the request in flight")
    Stream<DynamicTest> cancellationReachesTheRequest() {
        return forEachOperation(AsyncOperationsTest::assertCancellable);
    }

    private static void assertCancellable(Method method) throws Exception {
        Homeserver homeserver = new Homeserver(200);
        Object target = homeserver.asynchronous(method.getDeclaringClass());
        homeserver.hang();

        CompletableFuture<?> result = (CompletableFuture<?>) variant(target, method).invoke(target,
                Samples.arguments(method));
        CompletableFuture<?> sent = homeserver.inFlight();
        if (sent == null) {
            // The operation refused its arguments before any request.
            assertThat(result).isCompletedExceptionally();
            return;
        }
        result.cancel(true);

        Cancellations.assertReaches(sent);
    }

    private static Stream<DynamicTest> forEachOperation(Check check) {
        return operations().stream().map(method -> dynamicTest(method.toGenericString(), () -> {
            try {
                check.run(method);
            } catch (IllegalArgumentException e) {
                throw new AssertionError(method.toGenericString(), e);
            }
        }));
    }

    private interface Check {

        void run(Method method) throws Exception;
    }

    private static void assertSameBehaviour(Method method, int status) throws Exception {
        Homeserver blockingServer = new Homeserver(status);
        Object blocking = blockingServer.blocking(method.getDeclaringClass());
        Homeserver asyncServer = new Homeserver(status);
        Object asynchronous = asyncServer.asynchronous(method.getDeclaringClass());

        Object expected = null;
        Throwable expectedFailure = null;
        try {
            Object result = method.invoke(blocking, Samples.arguments(method));
            expected = result instanceof CompletableFuture<?> future ? future.get(5, TimeUnit.SECONDS) : result;
        } catch (InvocationTargetException e) {
            expectedFailure = e.getCause();
        } catch (ExecutionException e) {
            expectedFailure = e.getCause();
        }
        Object actual = null;
        Throwable actualFailure = null;
        try {
            CompletableFuture<?> future = (CompletableFuture<?>) variant(asynchronous, method).invoke(asynchronous,
                    Samples.arguments(method));
            actual = future.get(5, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            actualFailure = e.getCause();
        } catch (TimeoutException e) {
            throw new AssertionError("The future of " + method.getName() + " never completed", e);
        }

        assertThat(asyncServer.requests()).isEqualTo(blockingServer.requests());
        if (expectedFailure != null) {
            assertThat(actualFailure).isExactlyInstanceOf(expectedFailure.getClass());
        } else {
            assertThat(actualFailure).isNull();
            assertThat(comparable(actual)).isEqualTo(comparable(expected));
        }
    }

    private static Method variant(Object target, Method blocking) throws NoSuchMethodException {
        return Surfaces.pairs().get(blocking.getDeclaringClass()).getMethod(blocking.getName(),
                blocking.getParameterTypes());
    }

    // Results which hold a connection or a stream are compared by what identifies them.
    private static Object comparable(Object result) {
        if (result instanceof RoomManagement room) {
            return room.roomId();
        }
        if (result instanceof AsyncRoomManagement room) {
            return room.roomId();
        }
        if (result instanceof List<?> list) {
            List<Object> values = new ArrayList<>();
            list.forEach(value -> values.add(comparable(value)));
            return values;
        }
        if (result instanceof MediaDownload download) {
            return download.headers();
        }
        if (result instanceof AsyncMatrixClient) {
            return "client";
        }
        if (result != null && result.getClass().getSimpleName().equals("MatrixClientImpl")) {
            return "client";
        }
        // The duration of a ping is read from the sample response.
        return result instanceof Duration duration ? duration.toMillis() : result;
    }
}
