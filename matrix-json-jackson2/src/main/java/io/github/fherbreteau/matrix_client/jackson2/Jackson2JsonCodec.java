package io.github.fherbreteau.matrix_client.jackson2;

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

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;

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
import java.lang.reflect.Array;
import java.lang.reflect.InvocationTargetException;
import java.math.BigDecimal;
import java.math.BigInteger;

/**
 * Jackson 2 implementation of the SDK's JSON codec SPI.
 *
 * <p>
 * The codec is safe to share between threads after construction. It has no Matrix specification counterpart.
 */
public final class Jackson2JsonCodec implements JsonCodec {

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

    @SuppressWarnings("java:S3011")
    private Object convert(JsonNode node, Type type) throws ReflectiveOperationException, IOException {
        if (ModelJsonMapper.isExplicitNull(node)) {
            if (type == IdentityServer.BaseUrl.class)
                return new IdentityServer.BaseUrl.NoIdentityServer();
            if (type == PushValue.class)
                return new PushValue.NullValue();
            return null;
        }
        if (node == null || node.isNull()) {
            if (type == PushValue.class)
                return new PushValue.NullValue();
            return null;
        }
        if (type instanceof Class<?> targetClass) {
            if (targetClass == Object.class) {
                return toJavaValue(node);
            }
            if (targetClass == String.class) {
                if (!node.isTextual()) {
                    throw new IllegalArgumentException("Expected a string");
                }
                return node.textValue();
            }
            if (targetClass == int.class || targetClass == Integer.class) {
                return ModelJsonMapper.exactInteger(toJavaValue(node), Integer.MIN_VALUE, Integer.MAX_VALUE)
                        .intValueExact();
            }
            if (targetClass == long.class || targetClass == Long.class) {
                return ModelJsonMapper.exactInteger(toJavaValue(node), Long.MIN_VALUE, Long.MAX_VALUE).longValueExact();
            }
            if (targetClass == double.class || targetClass == Double.class) {
                if (!node.isNumber()) {
                    throw new IllegalArgumentException("Expected a number");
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
                return ModelJsonMapper.exactInteger(toJavaValue(node), Byte.MIN_VALUE, Byte.MAX_VALUE).byteValueExact();
            }
            if (targetClass == short.class || targetClass == Short.class) {
                return ModelJsonMapper.exactInteger(toJavaValue(node), Short.MIN_VALUE, Short.MAX_VALUE)
                        .shortValueExact();
            }
            if (targetClass == float.class || targetClass == Float.class) {
                return node.floatValue();
            }
            if (targetClass == BigInteger.class) {
                return ModelJsonMapper.exactInteger(toJavaValue(node), null, null).toBigIntegerExact();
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
                        ? Instant.ofEpochMilli(ModelJsonMapper
                                .exactInteger(toJavaValue(node), Long.MIN_VALUE, Long.MAX_VALUE).longValueExact())
                        : Instant.parse(node.asText());
            }
            if (targetClass == Duration.class) {
                return node.isNumber()
                        ? Duration.ofMillis(ModelJsonMapper
                                .exactInteger(toJavaValue(node), Long.MIN_VALUE, Long.MAX_VALUE).longValueExact())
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
                throw new IllegalArgumentException("Unknown enum value");
            }
            if (targetClass == CallVersion.class) {
                if (node.isIntegralNumber()) {
                    return new CallVersion.IntegerVersion(
                            ModelJsonMapper.exactInteger(toJavaValue(node), null, null).longValueExact());
                }
                if (node.isTextual()) {
                    return new CallVersion.StringVersion(node.textValue());
                }
                throw new IllegalArgumentException("Expected a call version string or integer");
            }
            if (targetClass == IdentityServer.BaseUrl.class) {
                if (node.isNull()) {
                    return IdentityServer.BaseUrl.NoIdentityServer.class.getDeclaredConstructor().newInstance();
                }
                if (!node.isTextual()) {
                    throw new IllegalArgumentException("Expected an identity server URL string");
                }
                Class<?> urlType = Class
                        .forName("io.github.fherbreteau.matrix_client.model.events.account.IdentityServer$BaseUrl$Url");
                return convert(node, urlType);
            }
            if (targetClass == PushValue.class) {
                if (node.isNull()) {
                    return new PushValue.NullValue();
                }
                Class<?> variant;
                if (node.isTextual()) {
                    variant = Class.forName("io.github.fherbreteau.matrix_client.model.push.PushValue$StringValue");
                } else if (node.isBoolean()) {
                    variant = Class.forName("io.github.fherbreteau.matrix_client.model.push.PushValue$BooleanValue");
                } else if (node.isIntegralNumber()) {
                    variant = Class.forName("io.github.fherbreteau.matrix_client.model.push.PushValue$IntegerValue");
                } else if (node.isNull()) {
                    variant = Class.forName("io.github.fherbreteau.matrix_client.model.push.PushValue$NullValue");
                    return variant.getDeclaredConstructor().newInstance();
                } else {
                    throw new IllegalArgumentException("Unsupported push value");
                }
                var componentType = variant.getRecordComponents()[0].getType();
                return variant.getDeclaredConstructor(componentType).newInstance(convert(node, componentType));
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
        return ModelJsonMapper.fromJsonValue(toJavaValue(node), type, (value, targetType) -> {
            try {
                JsonNode targetNode = mapper.valueToTree(value);
                if (targetType instanceof Class<?> targetClass && targetClass.isRecord() && targetNode.isTextual()) {
                    return convert(targetNode, targetType);
                }
                if (targetType instanceof Class<?> || targetType instanceof ParameterizedType)
                    return convert(targetNode, targetType);
                return mapper.treeToValue(targetNode, mapper.getTypeFactory().constructType(targetType));
            } catch (ReflectiveOperationException | IOException exception) {
                throw new RuntimeException(exception);
            }
        });
    }

    private Object convertRecord(JsonNode node, Class<?> recordType) throws ReflectiveOperationException, IOException {
        Object value = toJavaValue(node);
        return ModelJsonMapper.fromJsonRecord((Map<?, ?>) value, recordType, (raw, type) -> {
            if (ModelJsonMapper.isExplicitNull(raw)) {
                if (type == IdentityServer.BaseUrl.class)
                    return new IdentityServer.BaseUrl.NoIdentityServer();
                if (type == PushValue.class)
                    return new PushValue.NullValue();
                return null;
            }
            if (raw == null && type == IdentityServer.BaseUrl.class)
                return null;
            if (raw == null && type instanceof ParameterizedType parameterized
                    && parameterized.getRawType() == List.class
                    && parameterized.getActualTypeArguments()[0] == String.class)
                return List.of();
            if (raw == null && type instanceof ParameterizedType parameterized
                    && parameterized.getRawType() == Map.class)
                return Map.of();
            return ModelJsonMapper.fromJsonValue(raw, type, (item, targetType) -> {
                if (ModelJsonMapper.isExplicitNull(item)) {
                    if (targetType == IdentityServer.BaseUrl.class)
                        return new IdentityServer.BaseUrl.NoIdentityServer();
                    if (targetType == PushValue.class)
                        return new PushValue.NullValue();
                    return null;
                }
                try {
                    if (targetType instanceof Class<?> targetClass && targetClass.isRecord() && item instanceof String)
                        return convert(mapper.valueToTree(item), targetType);
                    JsonNode targetNode = mapper.valueToTree(item);
                    if (targetType == CallVersion.class)
                        return convert(targetNode, targetType);
                    if (targetType instanceof Class<?> target && target.isSealed())
                        return mapper.treeToValue(targetNode, target);
                    return targetType instanceof Class<?> || targetType instanceof ParameterizedType
                            ? convert(targetNode, targetType)
                            : mapper.treeToValue(targetNode, mapper.getTypeFactory().constructType(targetType));
                } catch (ReflectiveOperationException | IOException exception) {
                    throw new RuntimeException(exception);
                }
            });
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

    private Object toJsonValue(Object value) {
        return ModelJsonMapper.toJsonValue(value);
    }

}
