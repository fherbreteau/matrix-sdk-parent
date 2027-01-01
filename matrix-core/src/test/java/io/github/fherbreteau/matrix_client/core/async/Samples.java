package io.github.fherbreteau.matrix_client.core.async;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.account.EmailAddress;
import io.github.fherbreteau.matrix_client.model.events.message.RoomMessage;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;
import io.github.fherbreteau.matrix_client.model.events.state.room.Name;

/** Builds a value of any type that the public API takes or returns. */
final class Samples {

    private Samples() {
    }

    static Object[] arguments(Method method) {
        Type[] types = method.getGenericParameterTypes();
        Object[] arguments = new Object[types.length];
        for (int i = 0; i < types.length; i++) {
            // A timestamp is only allowed to application services.
            boolean eventTimestamp = types[i] == Instant.class && method.getName().startsWith("send");
            arguments[i] = eventTimestamp ? null : of(types[i]);
        }
        // Only one of the two positions of a push rule may be given.
        if (method.getName().equals("setPushRule")) {
            arguments[3] = null;
        }
        return arguments;
    }

    static Object of(Type type) {
        return of(type, 0);
    }

    private static Object of(Type type, int depth) {
        if (type instanceof ParameterizedType parameterized) {
            Class<?> raw = (Class<?>) parameterized.getRawType();
            if (raw == List.class) {
                return depth > 2 ? List.of() : List.of(of(parameterized.getActualTypeArguments()[0], depth + 1));
            }
            return of(raw, depth);
        }
        if (type instanceof WildcardType wildcard) {
            return of(wildcard.getUpperBounds()[0], depth);
        }
        return ofClass((Class<?>) type, depth);
    }

    private static Object ofClass(Class<?> type, int depth) {
        if (type == String.class || type == Object.class) {
            return "value";
        }
        if (type == boolean.class || type == Boolean.class) {
            return true;
        }
        if (type == int.class || type == Integer.class) {
            return 1;
        }
        if (type == long.class || type == Long.class) {
            return 1L;
        }
        if (type == double.class || type == Double.class) {
            return 0.5;
        }
        if (type.isArray()) {
            if (type.getComponentType().isPrimitive()) {
                return Array.newInstance(type.getComponentType(), 1);
            }
            Object array = Array.newInstance(type.getComponentType(), 1);
            Array.set(array, 0, ofClass(type.getComponentType(), depth + 1));
            return array;
        }
        if (type.isEnum()) {
            return type.getEnumConstants()[0];
        }
        Object known = known(type);
        if (known != null) {
            return known;
        }
        if (type.isInterface()) {
            Class<?>[] permitted = type.getPermittedSubclasses();
            return permitted == null ? null : ofClass(permitted[0], depth);
        }
        // Records which contain themselves stop at some depth.
        return type.isRecord() && depth <= 3 ? recordOf(type, depth) : null;
    }

    private static Object known(Class<?> type) {
        if (type == UserId.class) {
            return UserId.of("@alice:example.org");
        }
        if (type == RoomId.class) {
            return RoomId.of("!room:example.org");
        }
        if (type == RoomAlias.class) {
            return RoomAlias.of("#room:example.org");
        }
        if (type == RoomIdOrAlias.class) {
            return RoomIdOrAlias.of("!room:example.org");
        }
        if (type == EventId.class) {
            return EventId.of("$event");
        }
        if (type == DeviceId.class) {
            return DeviceId.of("DEVICE");
        }
        if (type == URI.class) {
            return URI.create("mxc://example.org/media");
        }
        if (type == Instant.class) {
            return Instant.ofEpochMilli(1);
        }
        if (type == Duration.class) {
            return Duration.ofMillis(1);
        }
        if (type == InputStream.class) {
            return new ByteArrayInputStream(new byte[] { 1 });
        }
        if (type == Map.class) {
            return Map.of();
        }
        if (type == List.class) {
            return List.of();
        }
        if (type == EmailAddress.class) {
            return EmailAddress.of("alice@example.org");
        }
        if (type == RoomMessage.class) {
            return new TextMessage("value", null, null, null, null, null, Map.of());
        }
        if (type == EventContent.class) {
            return new UnknownEventContent("value", Map.of());
        }
        if (type == StateEventContent.class) {
            return ofClass(Name.class, 0);
        }
        return null;
    }

    private static Object recordOf(Class<?> type, int depth) {
        RecordComponent[] components = type.getRecordComponents();
        Class<?>[] types = new Class<?>[components.length];
        Object[] values = new Object[components.length];
        for (int i = 0; i < components.length; i++) {
            types[i] = components[i].getType();
            values[i] = of(components[i].getGenericType(), depth + 1);
        }
        try {
            var constructor = type.getDeclaredConstructor(types);
            constructor.setAccessible(true);
            return constructor.newInstance(values);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("No sample for " + type, e);
        }
    }
}
