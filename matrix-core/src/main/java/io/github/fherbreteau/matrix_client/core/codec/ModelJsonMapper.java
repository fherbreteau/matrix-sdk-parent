package io.github.fherbreteau.matrix_client.core.codec;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.function.BiFunction;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;

/** Shared, dependency-free conversion between Matrix model values and neutral JSON-compatible Java values. */
public final class ModelJsonMapper {
    private static final String BASE_URL = "baseUrl";

    /** Marker passed to provider fallback converters for an explicit JSON {@code null} record field. */
    public enum ExplicitNull {
        INSTANCE
    }

    /** Returns whether a value is the marker used for an explicitly present JSON {@code null}. */
    public static boolean isExplicitNull(Object value) {
        return value == ExplicitNull.INSTANCE;
    }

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
    @SuppressWarnings("java:S3011")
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

    @SuppressWarnings("java:S3011")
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

    /**
     * Converts an ordered JSON object to a record. Provider-specific scalar conversion is delegated to the fallback.
     *
     * @param source     JSON object with wire-name keys
     * @param recordType destination record type
     * @param fallback   conversion for non-record and scalar values
     * @return record instance
     */
    public static Object fromJsonRecord(Map<?, ?> source, Class<?> recordType,
            BiFunction<Object, Type, Object> fallback) {
        RecordComponent[] components = recordType.getRecordComponents();
        Class<?>[] constructorTypes = new Class<?>[components.length];
        Object[] arguments = new Object[components.length];
        Set<String> consumed = new HashSet<>();
        List<Integer> extrasIndexes = new ArrayList<>();
        for (int index = 0; index < components.length; index++) {
            RecordComponent component = components[index];
            constructorTypes[index] = component.getType();
            if (isExtras(component.getName())) {
                extrasIndexes.add(index);
                continue;
            }
            String wireName = explicitWireName(component.getName());
            if (wireName == null)
                wireName = toWireName(component.getName());
            if (recordType == IdentityServer.class && component.getName().equals(BASE_URL))
                wireName = "base_url";
            boolean present = source.containsKey(wireName);
            Object raw = source.get(wireName);
            boolean explicitNullIdentityPreference = recordType == IdentityServer.class
                    && component.getName().equals(BASE_URL) && raw == null && present;
            if (recordType == IdentityServer.class && component.getName().equals(BASE_URL) && !(raw instanceof String)
                    && !explicitNullIdentityPreference) {
                present = false;
                raw = null;
            }
            if (!present && !component.getName().equals(wireName)) {
                present = source.containsKey(component.getName());
                raw = source.get(component.getName());
            }
            if (recordType == ServerDiscoveryInformation.class && component.getName().equals("identityServer")
                    && !source.containsKey("m.identity_server")) {
                present = false;
                raw = null;
            }
            if (present) {
                if (recordType != ServerDiscoveryInformation.class || !component.getName().equals("homeServer")) {
                    consumed.add(toWireName(component.getName()));
                    consumed.add(component.getName());
                }
                raw = normalizeField(component.getName(), raw);
                boolean explicitNull = (source.containsKey(wireName) && source.get(wireName) == null)
                        || (source.containsKey(component.getName()) && source.get(component.getName()) == null);
                arguments[index] = explicitNull ? fallback.apply(ExplicitNull.INSTANCE, component.getGenericType())
                        : fallback.apply(raw, component.getGenericType());
            }
        }
        assignExtras(source, components, arguments, extrasIndexes, consumed, fallback);
        return invokeConstructor(recordType, constructorTypes, arguments);
    }

    private static Object normalizeField(String name, Object value) {
        if (name.equals("via") && value == null)
            return List.of();
        if (name.equals("candidate") && value == null)
            return "";
        if (name.equals("order") && value instanceof Number)
            return null;
        if (name.equals("order") && value instanceof String order && !isValidSpaceOrder(order))
            return null;
        if (name.equals("alias") && value instanceof String alias && alias.isEmpty())
            return null;
        if (name.equals("allowIpLiterals") && value != null && !(value instanceof Boolean))
            return Boolean.TRUE;
        return value;
    }

    private static void assignExtras(Map<?, ?> source, RecordComponent[] components, Object[] arguments,
            List<Integer> extraIndexes, Set<String> consumed, BiFunction<Object, Type, Object> fallback) {
        if (extraIndexes.isEmpty())
            return;
        Map<String, Object> extras = new LinkedHashMap<>();
        source.forEach((key, item) -> {
            if (key instanceof String text && !consumed.contains(text))
                extras.put(text, item);
        });
        for (Integer index : extraIndexes) {
            Type generic = components[index].getGenericType();
            if (generic instanceof ParameterizedType parameterized
                    && parameterized.getActualTypeArguments()[1] != Object.class) {
                Map<String, Object> typedExtras = new LinkedHashMap<>();
                for (Map.Entry<String, Object> entry : extras.entrySet())
                    typedExtras.put(entry.getKey(),
                            toTypedValue(entry.getValue(), parameterized.getActualTypeArguments()[1], fallback));
                extras.putAll(typedExtras);
            }
            arguments[index] = extras;
        }
    }

    @SuppressWarnings("java:S3011")
    private static Object invokeConstructor(Class<?> recordType, Class<?>[] parameterTypes, Object[] arguments) {
        try {
            Constructor<?> constructor = recordType.getDeclaredConstructor(parameterTypes);
            if (!constructor.canAccess(null))
                constructor.setAccessible(true);
            return constructor.newInstance(arguments);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException("Could not construct model record", exception);
        }
    }

    private static Object toTypedValue(Object value, Type type, BiFunction<Object, Type, Object> fallback) {
        if (value == null)
            return null;
        if (type instanceof ParameterizedType parameterized && parameterized.getRawType() == List.class
                && value instanceof List<?> list) {
            return list.stream().map(item -> toTypedValue(item, parameterized.getActualTypeArguments()[0], fallback))
                    .toList();
        }
        return fallback.apply(value, type);
    }

    private static boolean isExtras(String name) {
        return name.equals(OTHER_PROPERTIES) || name.equals(OTHER);
    }

    private static boolean isValidSpaceOrder(String order) {
        return order.length() <= 50 && order.chars().allMatch(character -> character >= 0x20 && character <= 0x7e);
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
