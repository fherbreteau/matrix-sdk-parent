package io.github.fherbreteau.matrix_client.core.codec;

import java.lang.reflect.Array;
import java.lang.reflect.RecordComponent;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.UserId;

/** Shared, dependency-free conversion between Matrix model values and neutral JSON-compatible Java values. */
public final class ModelJsonMapper {
    private static final String OTHER = "other";
    private static final String OTHER_PROPERTIES = "otherProperties";

    private ModelJsonMapper() {
    }

    /**
     * Converts a supported model value to null, a JSON scalar, an insertion-ordered map, or a list. Record component
     * names are mapped to Matrix wire names and {@code otherProperties}/{@code other} are flattened.
     *
     * @param value value to convert
     * @return a neutral JSON-compatible value
     * @throws IllegalArgumentException if the value cannot be represented as JSON
     */
    public static Object toJsonValue(Object value) {
        if (value == null || value instanceof String || value instanceof Boolean || value instanceof Number) {
            return value;
        }
        if (value instanceof URI || value instanceof Instant || value instanceof UserId || value instanceof RoomId
                || value instanceof EventId || value instanceof DeviceId || value instanceof RoomAlias
                || value instanceof RoomIdOrAlias) {
            return value.toString();
        }
        if (value instanceof Duration duration) {
            return duration.toMillis();
        }
        if (value instanceof Enum<?> enumValue) {
            return enumValue.toString();
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, item) -> {
                if (!(key instanceof String)) {
                    throw new IllegalArgumentException("JSON object keys must be strings");
                }
                result.put((String) key, toJsonValue(item));
            });
            return result;
        }
        if (value instanceof Iterable<?> iterable) {
            ArrayList<Object> result = new ArrayList<>();
            iterable.forEach(item -> result.add(toJsonValue(item)));
            return result;
        }
        if (value.getClass().isArray()) {
            ArrayList<Object> result = new ArrayList<>(Array.getLength(value));
            for (int i = 0; i < Array.getLength(value); i++) {
                result.add(toJsonValue(Array.get(value, i)));
            }
            return result;
        }
        if (value.getClass().isRecord()) {
            RecordComponent[] components = value.getClass().getRecordComponents();
            if (components.length == 1 && components[0].getType() == String.class
                    && !components[0].getName().equals(OTHER_PROPERTIES)) {
                try {
                    var accessor = components[0].getAccessor();
                    if (!accessor.canAccess(value)) {
                        accessor.setAccessible(true);
                    }
                    return accessor.invoke(value);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalArgumentException("Could not read identifier value", e);
                }
            }
            return toJsonRecord(value, components);
        }
        throw new IllegalArgumentException("Unsupported JSON value type: " + value.getClass().getName());
    }

    private static Map<String, Object> toJsonRecord(Object value, RecordComponent[] components) {
        Map<String, Object> properties = new LinkedHashMap<>();
        Map<?, ?> extras = Map.of();
        for (RecordComponent component : components) {
            try {
                var accessor = component.getAccessor();
                if (!accessor.canAccess(value)) {
                    accessor.setAccessible(true);
                }
                Object componentValue = accessor.invoke(value);
                if (component.getName().equals(OTHER_PROPERTIES) || component.getName().equals(OTHER)) {
                    if (componentValue != null) {
                        if (!(componentValue instanceof Map<?, ?> map)) {
                            throw new IllegalArgumentException("otherProperties must be a map");
                        }
                        extras = map;
                    }
                } else {
                    String explicitName = explicitWireName(component.getName());
                    properties.put(explicitName == null ? toWireName(component.getName()) : explicitName,
                            toJsonValue(componentValue));
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalArgumentException("Could not read record component", e);
            }
        }
        extras.forEach((key, item) -> {
            if (!(key instanceof String)) {
                throw new IllegalArgumentException("JSON object keys must be strings");
            }
            properties.put((String) key, toJsonValue(item));
        });
        return properties;
    }

    /** Converts a Java component name to its Matrix JSON wire name. */
    public static String toWireName(String name) {
        if (name.startsWith("m_") || name.equals("userid") || name.equals("mTz") || name.equals("mTopic")
                || name.startsWith("sdp")) {
            return name;
        }
        StringBuilder wireName = new StringBuilder(name.length() + 4);
        for (int i = 0; i < name.length(); i++) {
            char character = name.charAt(i);
            if (Character.isUpperCase(character)) {
                wireName.append('_').append(Character.toLowerCase(character));
            } else {
                wireName.append(character);
            }
        }
        return wireName.toString();
    }

    /** Returns a special Matrix wire name, or {@code null} when ordinary name conversion applies. */
    public static String explicitWireName(String componentName) {
        return switch (componentName) {
        case "homeServer" -> "m.homeserver";
        case "identityServer" -> "m.identity_server";
        case "matrixImageSize" -> "matrix:image:size";
        case "ogImage" -> "og:image";
        case "mFullyRead" -> "m.fully_read";
        case "mRead" -> "m.read";
        case "mReadPrivate" -> "m.read.private";
        case "_default" -> "default";
        default -> null;
        };
    }
}
