package io.github.fherbreteau.matrix_client.core.async;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

class AsyncParityTest {

    // These send nothing to the homeserver.
    private static final Set<String> NOT_OPERATIONS = Set.of("eventMapper", "serverVersions",
            "authenticationFallbackUri", "async", "close");

    static List<Method> blockingOperations() {
        List<Method> methods = new ArrayList<>();
        for (Class<?> blocking : Surfaces.pairs().keySet()) {
            for (Method method : blocking.getMethods()) {
                if (!NOT_OPERATIONS.contains(method.getName()) && !method.isSynthetic()) {
                    methods.add(method);
                }
            }
        }
        return methods;
    }

    @TestFactory
    @DisplayName("Every blocking operation has its asynchronous variant")
    Stream<DynamicTest> everyOperationHasItsVariant() {
        return blockingOperations().stream()
                .map(method -> dynamicTest(method.toGenericString(), () -> assertHasVariant(method)));
    }

    private static void assertHasVariant(Method blocking) throws NoSuchMethodException {
        Class<?> asynchronous = Surfaces.pairs().get(blocking.getDeclaringClass());

        Method variant = asynchronous.getMethod(blocking.getName(), blocking.getParameterTypes());

        assertThat(variant.getGenericReturnType().getTypeName().replace(" ", ""))
                .isEqualTo(expectedType(blocking).replace('$', '.').replace(" ", ""));
    }

    private static String expectedType(Method blocking) {
        Class<?> raw = blocking.getReturnType();
        if (blocking.getName().equals("roomId")) {
            return name(raw);
        }
        if (Surfaces.pairs().containsKey(raw) && Surfaces.isAccessor(blocking)) {
            return name(Surfaces.pairs().get(raw));
        }
        if (raw == CompletableFuture.class) {
            return name(blocking.getGenericReturnType());
        }
        Type result = blocking.getGenericReturnType();
        String type = raw.isPrimitive() ? name(java.lang.invoke.MethodType.methodType(raw).wrap().returnType())
                : name(result);
        if (result instanceof ParameterizedType || raw == RoomManagement.class || raw == MatrixClient.class) {
            type = type.replace(RoomManagement.class.getName(), AsyncRoomManagement.class.getName())
                    .replace(MatrixClient.class.getName(), AsyncMatrixClient.class.getName());
        }
        return CompletableFuture.class.getName() + "<" + type + ">";
    }

    private static String name(Type type) {
        return type.getTypeName();
    }
}
