package io.github.fherbreteau.matrix_client.jackson2;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Jackson 2 implementation of the SDK's JSON codec SPI.
 *
 * <p>
 * The codec is safe to share between threads after construction. It has no Matrix specification counterpart.
 */
public final class Jackson2JsonCodec implements JsonCodec {

    private static final String OTHER = "other";
    private static final String OTHER_PROPERTIES = "otherProperties";
    private final ObjectMapper mapper;

    /**
     * Creates a codec with the module's default Jackson configuration.
     */
    public Jackson2JsonCodec() {
        mapper = createMapper();
    }

    @Override
    public <T> T deserialize(String json, Class<T> type) {
        Objects.requireNonNull(type, "type");
        return deserialize(json, TypeRef.of(type));
    }

    @Override
    public <T> T deserialize(String json, TypeRef<T> type) {
        Objects.requireNonNull(json, "json");
        Objects.requireNonNull(type, "type");
        try {
            JsonNode root = mapper.readTree(json);
            @SuppressWarnings("unchecked")
            T value = (T) convert(root, type.type());
            return value;
        } catch (IOException | ReflectiveOperationException | RuntimeException e) {
            Throwable cause = e instanceof java.lang.reflect.InvocationTargetException invocation
                    && invocation.getCause() != null ? invocation.getCause() : e;
            throw CodecMatrixException.deserializationException("Could not deserialize JSON value", cause);
        }
    }

    @Override
    public <T> String serialize(T value) {
        try {
            return CanonicalJsonWriter.write(toJsonValue(value));
        } catch (CodecMatrixException e) {
            throw e;
        } catch (RuntimeException e) {
            throw CodecMatrixException.serializationException("Could not serialize JSON value", e);
        }
    }

    @SuppressWarnings({ "java:S3776", "java:S3011" })
    private Object convert(JsonNode node, Type type) throws ReflectiveOperationException, IOException {
        if (node == null || node.isNull()) {
            return null;
        }
        if (type instanceof Class<?> targetClass) {
            if (targetClass == Object.class) {
                return toJavaValue(node);
            }
            if (targetClass == String.class) {
                return node.asText();
            }
            if (targetClass == int.class || targetClass == Integer.class) {
                return node.intValue();
            }
            if (targetClass == long.class || targetClass == Long.class) {
                return node.longValue();
            }
            if (targetClass == double.class || targetClass == Double.class) {
                return node.doubleValue();
            }
            if (targetClass == boolean.class || targetClass == Boolean.class) {
                return node.booleanValue();
            }
            if (targetClass == byte.class || targetClass == Byte.class) {
                return node.numberValue().byteValue();
            }
            if (targetClass == short.class || targetClass == Short.class) {
                return node.shortValue();
            }
            if (targetClass == float.class || targetClass == Float.class) {
                return node.floatValue();
            }
            if (targetClass == java.math.BigInteger.class) {
                return node.bigIntegerValue();
            }
            if (targetClass == java.math.BigDecimal.class) {
                return node.decimalValue();
            }
            if (targetClass == URI.class) {
                return URI.create(node.asText());
            }
            if (targetClass == Instant.class) {
                return node.isNumber() ? Instant.ofEpochMilli(node.longValue()) : Instant.parse(node.asText());
            }
            if (targetClass == Duration.class) {
                return node.isNumber() ? Duration.ofMillis(node.longValue()) : parseDuration(node.asText());
            }
            if (targetClass.isEnum()) {
                String enumValue = node.asText();
                for (Object constant : targetClass.getEnumConstants()) {
                    Enum<?> candidate = (Enum<?>) constant;
                    if (candidate.name().equals(enumValue) || candidate.toString().equals(enumValue)) {
                        return candidate;
                    }
                }
                throw new IllegalArgumentException("Unknown enum value");
            }
            if (targetClass.isRecord() && node.isTextual()) {
                var components = targetClass.getRecordComponents();
                if (components.length == 1 && components[0].getType() == String.class) {
                    Constructor<?> constructor = targetClass.getDeclaredConstructor(String.class);
                    if (!constructor.canAccess(null)) {
                        constructor.setAccessible(true);
                    }
                    return constructor.newInstance(node.asText());
                }
            }
            if (targetClass.isArray() && node.isArray()) {
                Class<?> componentType = targetClass.getComponentType();
                Object array = java.lang.reflect.Array.newInstance(componentType, node.size());
                for (int i = 0; i < node.size(); i++) {
                    java.lang.reflect.Array.set(array, i, convert(node.get(i), componentType));
                }
                return array;
            }
            if (Map.class.isAssignableFrom(targetClass) || List.class.isAssignableFrom(targetClass)) {
                return toJavaValue(node);
            }
            if (targetClass.isRecord() && node.isObject()) {
                return convertRecord(node, targetClass);
            }
            return mapper.treeToValue(node, targetClass);
        }
        if (type instanceof ParameterizedType parameterizedType) {
            Type rawType = parameterizedType.getRawType();
            Type[] arguments = parameterizedType.getActualTypeArguments();
            if (rawType == List.class || rawType == java.util.Collection.class) {
                List<Object> values = new ArrayList<>(node.size());
                if (!node.isArray()) {
                    throw new IllegalArgumentException("Expected a JSON array");
                }
                for (JsonNode item : node) {
                    values.add(convert(item, arguments[0]));
                }
                return List.copyOf(values);
            }
            if (rawType == Map.class) {
                if (!node.isObject()) {
                    throw new IllegalArgumentException("Expected a JSON object");
                }
                Map<Object, Object> values = new LinkedHashMap<>();
                node.properties().forEach(field -> {
                    try {
                        Object key = convert(mapper.valueToTree(field.getKey()), arguments[0]);
                        values.put(key, convert(field.getValue(), arguments[1]));
                    } catch (ReflectiveOperationException | IOException e) {
                        throw new RuntimeException(e);
                    }
                });
                return values;
            }
            return mapper.treeToValue(node, mapper.getTypeFactory().constructType(type));
        }
        throw new IllegalArgumentException("Unsupported reflective target type");
    }

    @SuppressWarnings("java:S3011")
    private Object convertRecord(JsonNode node, Class<?> recordType) throws ReflectiveOperationException, IOException {
        var components = recordType.getRecordComponents();
        Class<?>[] parameterTypes = new Class<?>[components.length];
        Object[] arguments = new Object[components.length];
        Map<String, Object> extras = new LinkedHashMap<>();
        java.util.Set<String> consumed = new java.util.HashSet<>();
        List<Integer> extrasIndexes = new ArrayList<>();
        for (int i = 0; i < components.length; i++) {
            var component = components[i];
            parameterTypes[i] = component.getType();
            if (component.getName().equals(OTHER_PROPERTIES) || component.getName().equals(OTHER)) {
                extrasIndexes.add(i);
                continue;
            }
            String jsonName = toWireName(component.getName());
            JsonNode field = findProperty(node, component.getName(), jsonName);
            if (field != null) {
                consumed.add(component.getName());
                consumed.add(jsonName);
            }
            arguments[i] = convert(field, component.getGenericType());
        }
        if (!extrasIndexes.isEmpty()) {
            node.properties().forEach(entry -> {
                if (!consumed.contains(entry.getKey())) {
                    extras.put(entry.getKey(), toJavaValue(entry.getValue()));
                }
            });
            for (Integer index : extrasIndexes) {
                arguments[index] = extras;
            }
        }
        Constructor<?> constructor = recordType.getDeclaredConstructor(parameterTypes);
        if (!constructor.canAccess(null)) {
            constructor.setAccessible(true);
        }
        return constructor.newInstance(arguments);
    }

    private JsonNode findProperty(JsonNode object, String componentName, String wireName) {
        String explicitName = explicitWireName(componentName);
        JsonNode field = object.get(explicitName != null ? explicitName : wireName);
        if (field == null && explicitName == null && !componentName.equals(wireName)) {
            field = object.get(componentName);
        }
        return field;
    }

    private String explicitWireName(String componentName) {
        return switch (componentName) {
        case "homeServer" -> "m.homeserver";
        case "identityServer" -> "m.identity_server";
        case "matrixImageSize" -> "matrix:image:size";
        case "ogImage" -> "og:image";
        case "mFullyRead" -> "m.fully_read";
        case "mRead" -> "m.read";
        case "mReadPrivate" -> "m.read.private";
        case "_default" -> "default";
        case OTHER -> null;
        default -> null;
        };
    }

    private Object toJavaValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isObject()) {
            Map<String, Object> result = new LinkedHashMap<>();
            node.properties().forEach(entry -> result.put(entry.getKey(), toJavaValue(entry.getValue())));
            return result;
        }
        if (node.isArray()) {
            List<Object> result = new ArrayList<>(node.size());
            node.forEach(item -> result.add(toJavaValue(item)));
            return List.copyOf(result);
        }
        if (node.isTextual()) {
            return node.textValue();
        }
        if (node.isBoolean()) {
            return node.booleanValue();
        }
        if (node.isIntegralNumber()) {
            return node.numberValue();
        }
        if (node.isFloatingPointNumber()) {
            return node.decimalValue();
        }
        return null;
    }

    private Duration parseDuration(String value) {
        try {
            return Duration.ofMillis(Long.parseLong(value));
        } catch (NumberFormatException ignored) {
            return Duration.parse(value);
        }
    }

    private ObjectMapper createMapper() {
        return JsonMapper.builder().configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .configure(DeserializationFeature.USE_BIG_INTEGER_FOR_INTS, false)
                .configure(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS, true)
                .configure(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL, false)
                .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION).build();
    }

    @SuppressWarnings("java:S3776")
    private Object toJsonValue(Object value) {
        if (value == null || value instanceof String || value instanceof Boolean || value instanceof Number) {
            return value;
        }
        if (value instanceof URI || value instanceof Instant) {
            return value.toString();
        }
        if (value instanceof UserId || value instanceof RoomId || value instanceof EventId || value instanceof DeviceId
                || value instanceof RoomAlias || value instanceof RoomIdOrAlias) {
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
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (!(entry.getKey() instanceof String key)) {
                    throw new IllegalArgumentException("JSON object keys must be strings");
                }
                result.put(key, toJsonValue(entry.getValue()));
            }
            return result;
        }
        if (value instanceof Iterable<?> iterable) {
            List<Object> result = new ArrayList<>();
            iterable.forEach(item -> result.add(toJsonValue(item)));
            return result;
        }
        if (value.getClass().isArray()) {
            int length = java.lang.reflect.Array.getLength(value);
            List<Object> result = new ArrayList<>(length);
            for (int i = 0; i < length; i++) {
                result.add(toJsonValue(java.lang.reflect.Array.get(value, i)));
            }
            return result;
        }
        if (value.getClass().isRecord()) {
            var components = value.getClass().getRecordComponents();
            if (components.length == 1 && components[0].getType() == String.class
                    && !components[0].getName().equals(OTHER_PROPERTIES)) {
                try {
                    return components[0].getAccessor().invoke(value);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalArgumentException("Could not read identifier value", e);
                }
            }
            return toJsonRecord(value);
        }
        throw new IllegalArgumentException("Unsupported JSON value type: " + value.getClass().getName());
    }

    @SuppressWarnings("java:S3776")
    private Map<String, Object> toJsonRecord(Object value) {
        Map<String, Object> properties = new TreeMap<>(UnicodeCodePointComparator.INSTANCE);
        Map<String, Object> extras = Map.of();
        for (var component : value.getClass().getRecordComponents()) {
            try {
                Object componentValue = component.getAccessor().invoke(value);
                if (component.getName().equals(OTHER_PROPERTIES) || component.getName().equals(OTHER)) {
                    if (componentValue != null) {
                        if (!(componentValue instanceof Map<?, ?> map)) {
                            throw new IllegalArgumentException("otherProperties must be a map");
                        }
                        @SuppressWarnings("unchecked")
                        Map<String, Object> typedMap = (Map<String, Object>) map;
                        extras = typedMap;
                    }
                    continue;
                }
                String wireName = explicitWireName(component.getName());
                properties.put(wireName != null ? wireName : toWireName(component.getName()),
                        toJsonValue(componentValue));
            } catch (ReflectiveOperationException e) {
                throw new IllegalArgumentException("Could not read record component", e);
            }
        }
        for (Map.Entry<String, Object> entry : extras.entrySet()) {
            properties.put(entry.getKey(), toJsonValue(entry.getValue()));
        }
        return properties;
    }

    private static String toWireName(String name) {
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

    private static final class CanonicalJsonWriter {
        private CanonicalJsonWriter() {
        }

        static String write(Object value) {
            StringBuilder output = new StringBuilder();
            append(value, output);
            return output.toString();
        }

        @SuppressWarnings("java:S3776")
        private static void append(Object value, StringBuilder output) {
            if (value == null) {
                output.append("null");
            } else if (value instanceof String string) {
                quote(string, output);
            } else if (value instanceof Boolean bool) {
                output.append(bool);
            } else if (value instanceof Number number) {
                appendNumber(number, output);
            } else if (value instanceof List<?> list) {
                output.append('[');
                for (int i = 0; i < list.size(); i++) {
                    if (i > 0) {
                        output.append(',');
                    }
                    append(list.get(i), output);
                }
                output.append(']');
            } else if (value instanceof Map<?, ?> map) {
                Map<String, Object> sorted = new TreeMap<>(UnicodeCodePointComparator.INSTANCE);
                map.forEach((key, item) -> sorted.put((String) key, item));
                output.append('{');
                Iterator<Map.Entry<String, Object>> iterator = sorted.entrySet().iterator();
                while (iterator.hasNext()) {
                    Map.Entry<String, Object> entry = iterator.next();
                    quote(entry.getKey(), output);
                    output.append(':');
                    append(entry.getValue(), output);
                    if (iterator.hasNext()) {
                        output.append(',');
                    }
                }
                output.append('}');
            } else {
                throw new IllegalArgumentException("Unsupported JSON value");
            }
        }

        private static void quote(String value, StringBuilder output) {
            output.append('"');
            for (int i = 0; i < value.length(); i++) {
                char character = value.charAt(i);
                switch (character) {
                case '"' -> output.append("\\\"");
                case '\\' -> output.append("\\\\");
                case '\b' -> output.append("\\b");
                case '\f' -> output.append("\\f");
                case '\n' -> output.append("\\n");
                case '\r' -> output.append("\\r");
                case '\t' -> output.append("\\t");
                default -> {
                    if (character <= 0x1f) {
                        output.append(String.format("\\u%04x", (int) character));
                    } else {
                        output.append(character);
                    }
                }
                }
            }
            output.append('"');
        }

        private static void appendNumber(Number number, StringBuilder output) {
            if (number instanceof java.math.BigInteger integer) {
                checkRange(integer);
                output.append(integer);
            } else if (number instanceof java.math.BigDecimal decimal) {
                output.append(decimal.stripTrailingZeros().toPlainString());
            } else if (number instanceof Double || number instanceof Float) {
                double value = number.doubleValue();
                if (!Double.isFinite(value)) {
                    throw new IllegalArgumentException("Non-finite numbers are not valid JSON values");
                }
                output.append(java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString());
            } else {
                appendNumber(java.math.BigInteger.valueOf(number.longValue()), output);
            }
        }

        private static void checkRange(java.math.BigInteger value) {
            java.math.BigInteger maximum = java.math.BigInteger.valueOf(9_007_199_254_740_991L);
            if (value.compareTo(maximum.negate()) < 0 || value.compareTo(maximum) > 0) {
                throw new IllegalArgumentException("Integer outside the Canonical JSON range");
            }
        }
    }

    private enum UnicodeCodePointComparator implements java.util.Comparator<String> {
        INSTANCE;

        @Override
        public int compare(String left, String right) {
            int leftOffset = 0;
            int rightOffset = 0;
            while (leftOffset < left.length() && rightOffset < right.length()) {
                int leftPoint = left.codePointAt(leftOffset);
                int rightPoint = right.codePointAt(rightOffset);
                if (leftPoint != rightPoint) {
                    return Integer.compare(leftPoint, rightPoint);
                }
                leftOffset += Character.charCount(leftPoint);
                rightOffset += Character.charCount(rightPoint);
            }
            return Integer.compare(left.length() - leftOffset, right.length() - rightOffset);
        }
    }
}
