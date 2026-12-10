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
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import io.github.fherbreteau.matrix_client.core.codec.CanonicalJsonWriter;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.ModelJsonMapper;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.call.CallVersion;
import io.github.fherbreteau.matrix_client.model.push.PushValue;
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Collection;

/**
 * Jackson 3 implementation of the SDK's JSON codec SPI.
 *
 * <p>
 * The codec is safe to share between threads after construction. It has no Matrix specification counterpart.
 */
public final class Jackson3JsonCodec implements JsonCodec {

    private static final String HIDDEN_IDENTITY_SERVER_URL = "io.github.fherbreteau.matrix_client.model.events.account.IdentityServer$BaseUrl$Url";
    private static final String HIDDEN_PUSH_STRING_VALUE = "io.github.fherbreteau.matrix_client.model.push.PushValue$StringValue";
    private static final String HIDDEN_PUSH_BOOLEAN_VALUE = "io.github.fherbreteau.matrix_client.model.push.PushValue$BooleanValue";
    private static final String HIDDEN_PUSH_INTEGER_VALUE = "io.github.fherbreteau.matrix_client.model.push.PushValue$IntegerValue";
    private static final String HIDDEN_PUSH_NULL_VALUE = "io.github.fherbreteau.matrix_client.model.push.PushValue$NullValue";
    private static final String UNKNOWN_ENUM_VALUE = "Unknown enum value";
    private static final String UNSUPPORTED_PUSH_VALUE = "Unsupported push value";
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
        return deserializeValue(json, type);
    }

    @Override
    public <T> T deserialize(String json, TypeRef<T> type) {
        Objects.requireNonNull(json, "json");
        Objects.requireNonNull(type, "type");
        return deserializeValue(json, type);
    }

    private <T> T deserializeValue(Object input, TypeRef<T> type) {
        try {
            JsonNode root = input instanceof byte[] bytes ? mapper.readTree(bytes) : mapper.readTree((String) input);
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
        return serialize(value, mode).getBytes(StandardCharsets.UTF_8);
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
        if (ModelJsonMapper.isExplicitNull(node)) {
            if (type == IdentityServer.BaseUrl.class)
                return IdentityServer.BaseUrl.NoIdentityServer.class.getDeclaredConstructor().newInstance();
            return convertNull(type);
        }
        if (node == null || node.isNull()) {
            return convertNull(type);
        }
        if (type instanceof Class<?> targetClass) {
            return convertClass(node, targetClass);
        }
        if (type instanceof ParameterizedType parameterizedType) {
            return convertParameterized(node, parameterizedType);
        }
        return mapper.treeToValue(node, mapper.getTypeFactory().constructType(type));
    }

    private Object convertNull(Type type) {
        return type == PushValue.class ? new PushValue.NullValue() : null;
    }

    private Object convertClass(JsonNode node, Class<?> targetClass) throws ReflectiveOperationException, IOException {
        if (targetClass == Object.class)
            return toJavaValue(node);
        if (targetClass == String.class)
            return node.stringValue();
        if (targetClass == int.class || targetClass == Integer.class)
            return exactInteger(node, Integer.MIN_VALUE, Integer.MAX_VALUE).intValueExact();
        if (targetClass == long.class || targetClass == Long.class)
            return exactInteger(node, Long.MIN_VALUE, Long.MAX_VALUE).longValueExact();
        if (targetClass == double.class || targetClass == Double.class)
            return node.doubleValue();
        if (targetClass == boolean.class || targetClass == Boolean.class)
            return node.booleanValue();
        if (targetClass == byte.class || targetClass == Byte.class)
            return exactInteger(node, Byte.MIN_VALUE, Byte.MAX_VALUE).byteValueExact();
        if (targetClass == short.class || targetClass == Short.class)
            return exactInteger(node, Short.MIN_VALUE, Short.MAX_VALUE).shortValueExact();
        if (targetClass == float.class || targetClass == Float.class)
            return node.floatValue();
        if (targetClass == BigInteger.class)
            return exactInteger(node, null, null).toBigIntegerExact();
        if (targetClass == BigDecimal.class)
            return node.decimalValue();
        if (targetClass == URI.class)
            return convertUri(node);
        if (targetClass == Instant.class)
            return convertInstant(node);
        if (targetClass == Duration.class)
            return convertDuration(node);
        if (targetClass.isEnum())
            return convertEnum(node, targetClass);
        if (targetClass == CallVersion.class)
            return convertCallVersion(node);
        if (targetClass == IdentityServer.BaseUrl.class)
            return convertIdentityServerBaseUrl(node);
        if (targetClass == PushValue.class)
            return convertPushValue(node);
        if (targetClass.isRecord() && node.isTextual())
            return convertScalarRecord(node, targetClass);
        if (targetClass == RoomAlias.class && node.isTextual() && node.textValue().isEmpty())
            return null;
        if (targetClass.isArray() && node.isArray())
            return mapper.treeToValue(node, targetClass);
        if (Map.class.isAssignableFrom(targetClass) || List.class.isAssignableFrom(targetClass))
            return mapper.treeToValue(node, targetClass);
        if (targetClass.isRecord() && node.isObject())
            return convertRecord(node, targetClass);
        if (targetClass.isSealed() && node.isObject())
            return convertSealedClass(node, targetClass);
        return mapper.treeToValue(node, targetClass);
    }

    private URI convertUri(JsonNode node) {
        if (!node.isTextual())
            throw new IllegalArgumentException("Expected a URI string");
        return URI.create(node.textValue());
    }

    private Instant convertInstant(JsonNode node) {
        return node.isNumber()
                ? Instant.ofEpochMilli(exactInteger(node, Long.MIN_VALUE, Long.MAX_VALUE).longValueExact())
                : Instant.parse(node.asText());
    }

    private Duration convertDuration(JsonNode node) {
        return node.isNumber() ? Duration.ofMillis(exactInteger(node, Long.MIN_VALUE, Long.MAX_VALUE).longValueExact())
                : parseDuration(node.asText());
    }

    private Object convertEnum(JsonNode node, Class<?> targetClass) {
        if (!node.isTextual())
            throw new IllegalArgumentException("Expected an enum identifier string");
        String value = node.textValue();
        for (Object constant : targetClass.getEnumConstants()) {
            if (((Enum<?>) constant).toString().equals(value))
                return constant;
        }
        throw new IllegalArgumentException(UNKNOWN_ENUM_VALUE);
    }

    private CallVersion convertCallVersion(JsonNode node) {
        if (node.isIntegralNumber())
            return new CallVersion.IntegerVersion(exactInteger(node, null, null).longValueExact());
        if (node.isTextual())
            return new CallVersion.StringVersion(node.textValue());
        throw new IllegalArgumentException("Expected a call version string or integer");
    }

    @SuppressWarnings("java:S3011")
    private Object convertScalarRecord(JsonNode node, Class<?> targetClass) throws ReflectiveOperationException {
        var components = targetClass.getRecordComponents();
        if (components.length == 1 && components[0].getType() == String.class) {
            Constructor<?> constructor = targetClass.getDeclaredConstructor(String.class);
            if (!constructor.canAccess(null))
                constructor.setAccessible(true);
            return constructor.newInstance(node.asText());
        }
        return mapper.treeToValue(node, targetClass);
    }

    private Object convertSealedClass(JsonNode node, Class<?> targetClass) {
        Class<?>[] permitted = targetClass.getPermittedSubclasses();
        if (permitted.length == 1 && permitted[0].isRecord())
            return convertRecord(node, permitted[0]);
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
            throw new IllegalArgumentException("Expected a number");
        }
        BigDecimal value = node.decimalValue();
        BigInteger integer = value.toBigIntegerExact();
        if (minimum != null && integer.compareTo(BigInteger.valueOf(minimum.longValue())) < 0
                || maximum != null && integer.compareTo(BigInteger.valueOf(maximum.longValue())) > 0) {
            throw new IllegalArgumentException("Integer is out of range");
        }
        return new BigDecimal(integer);
    }

    private Object convertRecord(JsonNode node, Class<?> recordType) {
        Object value = toJavaValue(node);
        return ModelJsonMapper.fromJsonRecord((Map<?, ?>) value, recordType, (raw, type) -> {
            try {
                if (ModelJsonMapper.isExplicitNull(raw)) {
                    if (type == IdentityServer.BaseUrl.class)
                        return new IdentityServer.BaseUrl.NoIdentityServer();
                    if (type == PushValue.class)
                        return new PushValue.NullValue();
                    return null;
                }
                if (raw == null && type instanceof ParameterizedType parameterized
                        && parameterized.getRawType() == List.class
                        && parameterized.getActualTypeArguments()[0] == String.class)
                    return List.of();
                if (raw == null && type == IdentityServer.BaseUrl.class)
                    return null;
                if (raw == null && type instanceof ParameterizedType parameterized
                        && parameterized.getRawType() == Map.class)
                    return Map.of();
                return convert(mapper.valueToTree(raw), type);
            } catch (ReflectiveOperationException | IOException exception) {
                throw new RuntimeException(exception);
            }
        });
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
            return node.stringValue();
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

    private Object toJsonValue(Object value) {
        return ModelJsonMapper.toJsonValue(value);
    }

}
