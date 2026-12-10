package io.github.fherbreteau.matrix_client.jackson3;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import io.github.fherbreteau.matrix_client.core.codec.CanonicalJsonWriter;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.call.CallVersion;
import io.github.fherbreteau.matrix_client.model.push.PushValue;
import java.lang.reflect.Array;
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Collection;
import java.util.HashSet;

/**
 * Jackson 3 implementation of the SDK's JSON codec SPI.
 *
 * <p>
 * The codec is safe to share between threads after construction. It has no Matrix specification counterpart.
 */
public final class Jackson3JsonCodec implements JsonCodec {

    private static final String OTHER = "other";
    private static final String OTHER_PROPERTIES = "otherProperties";
    private static final String HIDDEN_IDENTITY_SERVER_URL = "io.github.fherbreteau.matrix_client.model.events.account.IdentityServer$BaseUrl$Url";
    private static final String HIDDEN_PUSH_STRING_VALUE = "io.github.fherbreteau.matrix_client.model.push.PushValue$StringValue";
    private static final String HIDDEN_PUSH_BOOLEAN_VALUE = "io.github.fherbreteau.matrix_client.model.push.PushValue$BooleanValue";
    private static final String HIDDEN_PUSH_INTEGER_VALUE = "io.github.fherbreteau.matrix_client.model.push.PushValue$IntegerValue";
    private static final String HIDDEN_PUSH_NULL_VALUE = "io.github.fherbreteau.matrix_client.model.push.PushValue$NullValue";
    private static final String EXPECTED_JSON_STRING = "Expected a string";
    private static final String EXPECTED_JSON_NUMBER = "Expected a number";
    private static final String UNKNOWN_ENUM_VALUE = "Unknown enum value";
    private static final String UNSUPPORTED_PUSH_VALUE = "Unsupported push value";
    private static final String COULD_NOT_READ_RECORD_COMPONENT = "Could not read record component";
    private final ObjectMapper mapper;

    /**
     * Creates a codec with the module's default Jackson configuration.
     */
    public Jackson3JsonCodec() {
        mapper = createMapper();
    }

    @Override
    public <T> T deserialize(String json, Class<T> type) {
        Objects.requireNonNull(type, "type");
        return deserialize(json, TypeRef.of(type));
    }

    @Override
    public <T> T deserialize(byte[] json, Class<T> type) {
        Objects.requireNonNull(json, "json");
        Objects.requireNonNull(type, "type");
        return deserialize(json, TypeRef.of(type));
    }

    @Override
    public <T> T deserialize(byte[] json, TypeRef<T> type) {
        Objects.requireNonNull(json, "json");
        Objects.requireNonNull(type, "type");
        try {
            JsonNode root = mapper.readTree(json);
            @SuppressWarnings("unchecked")
            T value = (T) convert(root, type.type());
            return value;
        } catch (IOException | ReflectiveOperationException | RuntimeException e) {
            Throwable cause = e instanceof InvocationTargetException invocation && invocation.getCause() != null
                    ? invocation.getCause()
                    : e;
            throw CodecMatrixException.deserializationException("Could not deserialize JSON value", cause);
        }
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
            Throwable cause = e instanceof InvocationTargetException invocation && invocation.getCause() != null
                    ? invocation.getCause()
                    : e;
            throw CodecMatrixException.deserializationException("Could not deserialize JSON value", cause);
        }
    }

    @Override
    public <T> String serialize(T value) {
        return serialize(value, JsonSerializationMode.REQUEST);
    }

    @Override
    public <T> byte[] serializeToBytes(T value) {
        return serializeToBytes(value, JsonSerializationMode.REQUEST);
    }

    @Override
    public <T> byte[] serializeToBytes(T value, JsonSerializationMode mode) {
        Objects.requireNonNull(mode, "mode");
        try {
            return CanonicalJsonWriter.write(toJsonValue(value), mode).getBytes(StandardCharsets.UTF_8);
        } catch (CodecMatrixException e) {
            throw e;
        } catch (RuntimeException e) {
            throw CodecMatrixException.serializationException("Could not serialize JSON value", e);
        }
    }

    @Override
    public <T> String serialize(T value, JsonSerializationMode mode) {
        Objects.requireNonNull(mode, "mode");
        try {
            return CanonicalJsonWriter.write(toJsonValue(value), mode);
        } catch (CodecMatrixException e) {
            throw e;
        } catch (RuntimeException e) {
            throw CodecMatrixException.serializationException("Could not serialize JSON value", e);
        }
    }

    private Object convert(JsonNode node, Type type) throws ReflectiveOperationException, IOException {
        if (node == null || node.isNull()) {
            return convertNull(type);
        }
        if (type instanceof Class<?> targetClass) {
            return convertClass(node, targetClass);
        }
        if (type instanceof ParameterizedType parameterizedType) {
            return convertParameterized(node, parameterizedType);
        }
        throw new IllegalArgumentException("Unsupported reflective target type");
    }

    private Object convertNull(Type type) {
        return type == PushValue.class ? new PushValue.NullValue() : null;
    }

    @SuppressWarnings({ "java:S3776", "java:S3011" })
    private Object convertClass(JsonNode node, Class<?> targetClass) throws ReflectiveOperationException, IOException {
        if (targetClass == Object.class) {
            return toJavaValue(node);
        }
        if (targetClass == String.class) {
            if (!node.isString()) {
                throw new IllegalArgumentException(EXPECTED_JSON_STRING);
            }
            return node.stringValue();
        }
        if (targetClass == int.class || targetClass == Integer.class) {
            return exactInteger(node, Integer.MIN_VALUE, Integer.MAX_VALUE).intValueExact();
        }
        if (targetClass == long.class || targetClass == Long.class) {
            return exactInteger(node, Long.MIN_VALUE, Long.MAX_VALUE).longValueExact();
        }
        if (targetClass == double.class || targetClass == Double.class) {
            if (!node.isNumber()) {
                throw new IllegalArgumentException(EXPECTED_JSON_NUMBER);
            }
            return node.doubleValue();
        }
        if (targetClass == boolean.class || targetClass == Boolean.class) {
            if (!node.isBoolean()) {
                throw new IllegalArgumentException("Expected a boolean");
            }
            return node.booleanValue();
        }
        if (targetClass == byte.class || targetClass == Byte.class) {
            return exactInteger(node, Byte.MIN_VALUE, Byte.MAX_VALUE).byteValueExact();
        }
        if (targetClass == short.class || targetClass == Short.class) {
            return exactInteger(node, Short.MIN_VALUE, Short.MAX_VALUE).shortValueExact();
        }
        if (targetClass == float.class || targetClass == Float.class) {
            return node.floatValue();
        }
        if (targetClass == BigInteger.class) {
            return exactInteger(node, null, null).toBigIntegerExact();
        }
        if (targetClass == BigDecimal.class) {
            return node.decimalValue();
        }
        if (targetClass == URI.class) {
            if (!node.isTextual()) {
                throw new IllegalArgumentException("Expected a URI string");
            }
            return URI.create(node.textValue());
        }
        if (targetClass == Instant.class) {
            return node.isNumber()
                    ? Instant.ofEpochMilli(exactInteger(node, Long.MIN_VALUE, Long.MAX_VALUE).longValueExact())
                    : Instant.parse(node.asText());
        }
        if (targetClass == Duration.class) {
            return node.isNumber()
                    ? Duration.ofMillis(exactInteger(node, Long.MIN_VALUE, Long.MAX_VALUE).longValueExact())
                    : parseDuration(node.asText());
        }
        if (targetClass.isEnum()) {
            if (!node.isTextual()) {
                throw new IllegalArgumentException("Expected an enum identifier string");
            }
            String enumValue = node.textValue();
            for (Object constant : targetClass.getEnumConstants()) {
                Enum<?> candidate = (Enum<?>) constant;
                if (candidate.toString().equals(enumValue)) {
                    return candidate;
                }
            }
            throw new IllegalArgumentException(UNKNOWN_ENUM_VALUE);
        }
        if (targetClass == CallVersion.class) {
            if (node.isIntegralNumber()) {
                return new CallVersion.IntegerVersion(exactInteger(node, null, null).longValueExact());
            }
            if (node.isTextual()) {
                return new CallVersion.StringVersion(node.textValue());
            }
            throw new IllegalArgumentException("Expected a call version string or integer");
        }
        if (targetClass == IdentityServer.BaseUrl.class) {
            return convertIdentityServerBaseUrl(node);
        }
        if (targetClass == PushValue.class) {
            return convertPushValue(node);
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
        if (targetClass == RoomAlias.class && node.isTextual() && node.textValue().isEmpty()) {
            return null;
        }
        if (targetClass.isArray() && node.isArray()) {
            Class<?> componentType = targetClass.getComponentType();
            Object array = Array.newInstance(componentType, node.size());
            for (int i = 0; i < node.size(); i++) {
                Array.set(array, i, convert(node.get(i), componentType));
            }
            return array;
        }
        if (Map.class.isAssignableFrom(targetClass) || List.class.isAssignableFrom(targetClass)) {
            return toJavaValue(node);
        }
        if (targetClass.isRecord() && node.isObject()) {
            return convertRecord(node, targetClass);
        }
        if (targetClass.isSealed() && node.isObject()) {
            Class<?>[] permitted = targetClass.getPermittedSubclasses();
            if (permitted.length == 1 && permitted[0].isRecord()) {
                return convertRecord(node, permitted[0]);
            }
        }
        return mapper.treeToValue(node, targetClass);
    }

    private Object convertIdentityServerBaseUrl(JsonNode node) throws ReflectiveOperationException, IOException {
        if (node.isNull())
            return IdentityServer.BaseUrl.NoIdentityServer.class.getDeclaredConstructor().newInstance();
        if (!node.isTextual())
            throw new IllegalArgumentException("Expected an identity server URL string");
        return convert(node, Class.forName(HIDDEN_IDENTITY_SERVER_URL));
    }

    private Object convertPushValue(JsonNode node) throws ReflectiveOperationException, IOException {
        if (node.isNull())
            return new PushValue.NullValue();
        Class<?> variant = pushValueClass(node);
        if (variant == null)
            throw new IllegalArgumentException(UNSUPPORTED_PUSH_VALUE);
        Class<?> componentType = variant.getRecordComponents()[0].getType();
        Constructor<?> constructor = variant.getDeclaredConstructor(componentType);
        return constructor.newInstance(convert(node, componentType));
    }

    private Class<?> pushValueClass(JsonNode node) throws ClassNotFoundException {
        if (node.isTextual())
            return Class.forName(HIDDEN_PUSH_STRING_VALUE);
        if (node.isBoolean())
            return Class.forName(HIDDEN_PUSH_BOOLEAN_VALUE);
        if (node.isIntegralNumber())
            return Class.forName(HIDDEN_PUSH_INTEGER_VALUE);
        if (node.isNull())
            return Class.forName(HIDDEN_PUSH_NULL_VALUE);
        return null;
    }

    private Object convertParameterized(JsonNode node, ParameterizedType parameterizedType)
            throws ReflectiveOperationException, IOException {
        Type rawType = parameterizedType.getRawType();
        Type[] arguments = parameterizedType.getActualTypeArguments();
        if (rawType == List.class || rawType == Collection.class) {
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
        return mapper.treeToValue(node, mapper.getTypeFactory().constructType(parameterizedType));
    }

    private BigDecimal exactInteger(JsonNode node, Number minimum, Number maximum) {
        if (!node.isNumber()) {
            throw new IllegalArgumentException(EXPECTED_JSON_NUMBER);
        }
        BigDecimal value = node.decimalValue();
        BigInteger integer = value.toBigIntegerExact();
        if (minimum != null && integer.compareTo(BigInteger.valueOf(minimum.longValue())) < 0
                || maximum != null && integer.compareTo(BigInteger.valueOf(maximum.longValue())) > 0) {
            throw new IllegalArgumentException("Integer is out of range");
        }
        return new BigDecimal(integer);
    }

    private Object convertExplicitNull(JsonNode node, Class<?> componentType)
            throws ReflectiveOperationException, IOException {
        if (componentType == IdentityServer.BaseUrl.class) {
            Class<?> noUrlType = Class.forName(
                    "io.github.fherbreteau.matrix_client.model.events.account.IdentityServer$BaseUrl$NoIdentityServer");
            return noUrlType.getDeclaredConstructor().newInstance();
        }
        if (componentType == PushValue.class) {
            Class<?> nullType = Class.forName(HIDDEN_PUSH_NULL_VALUE);
            return nullType.getDeclaredConstructor().newInstance();
        }
        return convert(node, componentType);
    }

    @SuppressWarnings({ "java:S3011", "java:S3776" })
    private Object convertRecord(JsonNode node, Class<?> recordType) throws ReflectiveOperationException, IOException {
        var components = recordType.getRecordComponents();
        Class<?>[] parameterTypes = new Class<?>[components.length];
        Object[] arguments = new Object[components.length];
        Map<String, Object> extras = new LinkedHashMap<>();
        Set<String> consumed = new HashSet<>();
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
            if (field != null && field.isNull()) {
                arguments[i] = convertExplicitNull(field, component.getType());
            } else {
                arguments[i] = convert(field, component.getGenericType());
            }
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
        if (componentName.equals("order") && object.has(wireName) && !isValidSpaceOrder(object.get(wireName))) {
            return null;
        }
        if (componentName.equals("alias") && object.has(wireName) && object.get(wireName).isTextual()
                && object.get(wireName).textValue().isEmpty()) {
            return null;
        }
        if (componentName.equals("allowIpLiterals") && object.has(wireName) && !object.get(wireName).isBoolean()) {
            return mapper.valueToTree(true);
        }
        JsonNode field = object.get(explicitName != null ? explicitName : wireName);
        if (field == null && explicitName == null && !componentName.equals(wireName)) {
            field = object.get(componentName);
        }
        return field;
    }

    private boolean isValidSpaceOrder(JsonNode value) {
        if (!value.isTextual()) {
            return false;
        }
        String order = value.textValue();
        return order.length() <= 50 && order.chars().allMatch(character -> character >= 0x20 && character <= 0x7e);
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
            return result;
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
                .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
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
            int length = Array.getLength(value);
            List<Object> result = new ArrayList<>(length);
            for (int i = 0; i < length; i++) {
                result.add(toJsonValue(Array.get(value, i)));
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
        Map<String, Object> properties = new LinkedHashMap<>();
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
                throw new IllegalArgumentException(COULD_NOT_READ_RECORD_COMPONENT, e);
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

}
