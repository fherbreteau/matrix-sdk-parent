package io.github.fherbreteau.matrix_client.jsonb;

import java.io.StringReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.codec.CanonicalJsonWriter;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.ModelJsonMapper;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.call.CallVersion;
import io.github.fherbreteau.matrix_client.model.push.PushValue;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonNumber;
import jakarta.json.JsonObject;
import jakarta.json.JsonString;
import jakarta.json.JsonValue;

/**
 * JSON-B implementation of the SDK's JSON codec SPI.
 *
 * <p>
 * The codec is safe to share between threads after construction. It has no Matrix specification counterpart.
 */
public final class JsonbJsonCodec implements JsonCodec {

    /**
     * Creates a codec using the module's standard wire naming convention, for {@link java.util.ServiceLoader} use.
     */
    public JsonbJsonCodec() {
    }

    @Override
    public <T> T deserialize(String json, Class<T> type) {
        Objects.requireNonNull(type, "type");
        return deserialize(json, TypeRef.of(type));
    }

    @Override
    public <T> T deserialize(byte[] json, Class<T> type) {
        Objects.requireNonNull(json, "json");
        return deserialize(new String(json, StandardCharsets.UTF_8), type);
    }

    @Override
    public <T> T deserialize(String json, TypeRef<T> type) {
        Objects.requireNonNull(json, "json");
        Objects.requireNonNull(type, "type");
        try {
            JsonValue root;
            try (var reader = Json.createReader(new StringReader(json))) {
                root = reader.readValue();
            }
            @SuppressWarnings("unchecked")
            T value = (T) convert(root, type.type());
            return value;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            throw CodecMatrixException.deserializationException("Could not deserialize JSON value", exception);
        }
    }

    @Override
    public <T> T deserialize(byte[] json, TypeRef<T> type) {
        Objects.requireNonNull(json, "json");
        return deserialize(new String(json, StandardCharsets.UTF_8), type);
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
            return CanonicalJsonWriter.write(normalize(value), mode);
        } catch (CodecMatrixException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw CodecMatrixException.serializationException("Could not serialize JSON value", exception);
        }
    }

    private Object normalize(Object value) {
        return ModelJsonMapper.toJsonValue(value);
    }

    private Object convert(JsonValue node, Type type) throws ReflectiveOperationException {
        if (node == null || node == JsonValue.NULL)
            return convertNull(type);
        if (type instanceof Class<?> targetClass)
            return convertClass(node, targetClass);
        return ModelJsonMapper.fromJsonValue(toNeutral(node), type, this::convertNeutral);
    }

    private Object convertNull(Type type) throws ReflectiveOperationException {
        if (type == PushValue.class)
            return new PushValue.NullValue();
        if (type == IdentityServer.BaseUrl.class)
            return IdentityServer.BaseUrl.NoIdentityServer.class.getDeclaredConstructor().newInstance();
        if (type == boolean.class)
            throw new IllegalArgumentException("JSON null is not a valid primitive boolean");
        return null;
    }

    private Object convertClass(JsonValue node, Class<?> type) throws ReflectiveOperationException {
        if (type == Object.class)
            return toNeutral(node);
        if (type == String.class)
            return stringValue(node);
        if (type == boolean.class || type == Boolean.class)
            return ModelJsonMapper.convertScalar(toNeutral(node), type, this::convertNeutral);
        if (ModelJsonMapper.isIntegerType(type) || type == java.math.BigInteger.class || type == BigDecimal.class)
            return ModelJsonMapper.convertScalar(toNeutral(node), type, this::convertNeutral);
        if (type == double.class || type == Double.class)
            return numberValue(node).doubleValue();
        if (type == float.class || type == Float.class)
            return numberValue(node).floatValue();
        if (type == URI.class)
            return URI.create(stringValue(node));
        if (type == Instant.class)
            return node.getValueType() == JsonValue.ValueType.NUMBER ? Instant.ofEpochMilli(
                    ModelJsonMapper.exactInteger(toNeutral(node), Long.MIN_VALUE, Long.MAX_VALUE).longValueExact())
                    : Instant.parse(stringValue(node));
        if (type == Duration.class)
            return node.getValueType() == JsonValue.ValueType.NUMBER ? Duration.ofMillis(
                    ModelJsonMapper.exactInteger(toNeutral(node), Long.MIN_VALUE, Long.MAX_VALUE).longValueExact())
                    : ModelJsonMapper.parseDuration(stringValue(node));
        if (type.isEnum())
            return convertEnum(node, type);
        if (type == CallVersion.class)
            return convertCallVersion(node);
        if (type == PushValue.class)
            return convertPushValue(node);
        if (type == IdentityServer.BaseUrl.class)
            return new IdentityServer.BaseUrl.Url(URI.create(stringValue(node)));
        if (type == RoomAlias.class && node.getValueType() == JsonValue.ValueType.STRING
                && ((JsonString) node).getString().isEmpty())
            return null;
        if (type.isRecord() && node.getValueType() == JsonValue.ValueType.STRING)
            return convertScalarRecord(node, type);
        if (type.isArray() && node instanceof JsonArray array)
            return convertArray(array, type.getComponentType());
        if (Map.class.isAssignableFrom(type) || List.class.isAssignableFrom(type))
            return toNeutral(node);
        if (type.isRecord() && node instanceof JsonObject object)
            return convertRecord(object, type);
        if (type.isSealed() && node instanceof JsonObject object && type.getPermittedSubclasses().length == 1)
            return convertRecord(object, type.getPermittedSubclasses()[0]);
        throw new IllegalArgumentException("Unsupported target type: " + type.getTypeName());
    }

    private String stringValue(JsonValue node) {
        if (!(node instanceof JsonString string))
            throw new IllegalArgumentException("Expected a string");
        return string.getString();
    }

    private BigDecimal numberValue(JsonValue node) {
        if (!(node instanceof JsonNumber number))
            throw new IllegalArgumentException("Expected a number");
        return number.bigDecimalValue();
    }

    private Object convertEnum(JsonValue node, Class<?> target) {
        if (!(node instanceof JsonString string))
            throw new IllegalArgumentException("Expected an enum identifier string");
        String text = string.getString();
        for (Object constant : target.getEnumConstants()) {
            if (((ProtocolEnumValue) constant).wireValue().equals(text))
                return constant;
        }
        throw new IllegalArgumentException("Unknown enum value");
    }

    private CallVersion convertCallVersion(JsonValue node) {
        if (node instanceof JsonNumber number && number.isIntegral())
            return new CallVersion.IntegerVersion(
                    ModelJsonMapper.exactInteger(toNeutral(node), null, null).longValueExact());
        return new CallVersion.StringVersion(stringValue(node));
    }

    private PushValue convertPushValue(JsonValue node) {
        return switch (node.getValueType()) {
        case STRING -> new PushValue.StringValue(((JsonString) node).getString());
        case TRUE -> new PushValue.BooleanValue(Boolean.TRUE);
        case FALSE -> new PushValue.BooleanValue(Boolean.FALSE);
        case NUMBER ->
            new PushValue.IntegerValue(ModelJsonMapper.exactInteger(toNeutral(node), null, null).longValueExact());
        default -> throw new IllegalArgumentException("Unsupported push value");
        };
    }

    @SuppressWarnings("java:S3011")
    private Object convertScalarRecord(JsonValue node, Class<?> target) throws ReflectiveOperationException {
        var components = target.getRecordComponents();
        if (components.length == 1 && components[0].getType() == String.class
                && ModelJsonMapper.isIdentifierRecord(target)) {
            Constructor<?> constructor = target.getDeclaredConstructor(String.class);
            if (!constructor.canAccess(null))
                constructor.setAccessible(true);
            return constructor.newInstance(((JsonString) node).getString());
        }
        throw new IllegalArgumentException("Unsupported scalar record target: " + target.getName());
    }

    private Object convertArray(JsonArray array, Class<?> componentType) throws ReflectiveOperationException {
        Object result = java.lang.reflect.Array.newInstance(componentType, array.size());
        for (int index = 0; index < array.size(); index++)
            java.lang.reflect.Array.set(result, index, convert(array.get(index), componentType));
        return result;
    }

    private Object convertRecord(JsonObject object, Class<?> type) {
        return ModelJsonMapper.fromJsonRecord(toNeutralMap(object), type, this::convertRecordComponent);
    }

    private Object convertRecordComponent(Object raw, Type type) {
        return ModelJsonMapper.fromJsonRecordField(raw, type, this::convertNeutral);
    }

    private Object convertNeutral(Object value, Type type) {
        try {
            if (ModelJsonMapper.isExplicitNull(value))
                return convertNull(type);
            if (value == null)
                return convertNull(type);
            JsonValue node = toJsonValueNode(value);
            if (type instanceof Class<?> targetClass && targetClass.isRecord()
                    && node.getValueType() == JsonValue.ValueType.STRING)
                return convertScalarRecord(node, targetClass);
            return convert(node, type);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException(exception);
        }
    }

    private Map<String, Object> toNeutralMap(JsonObject object) {
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        object.forEach((key, value) -> result.put(key, toNeutral(value)));
        return result;
    }

    private Object toNeutral(JsonValue node) {
        return ModelJsonMapper.toNeutralJsonValue(node, JSONB_TREE_ADAPTER);
    }

    private static final ModelJsonMapper.JsonTreeAdapter<JsonValue> JSONB_TREE_ADAPTER = ModelJsonMapper
            .jsonTreeAdapter(node -> node == null || node == JsonValue.NULL, node -> node instanceof JsonObject,
                    node -> node instanceof JsonArray, node -> node instanceof JsonString,
                    node -> node == JsonValue.TRUE || node == JsonValue.FALSE,
                    node -> node instanceof JsonNumber number && number.isIntegral(),
                    node -> node instanceof JsonNumber number && !number.isIntegral(),
                    node -> ((JsonString) node).getString(),
                    node -> node == JsonValue.TRUE ? Boolean.TRUE : Boolean.FALSE,
                    node -> ((JsonNumber) node).bigIntegerValue(), node -> ((JsonNumber) node).bigDecimalValue(),
                    node -> ((JsonObject) node).entrySet(), JsonbJsonCodec::arrayElements);

    private static Iterable<JsonValue> arrayElements(JsonValue node) {
        List<JsonValue> values = new ArrayList<>(((JsonArray) node).size());
        ((JsonArray) node).forEach(values::add);
        return values;
    }

    private JsonValue toJsonValueNode(Object value) {
        if (value == null)
            return JsonValue.NULL;
        if (value instanceof String string)
            return Json.createValue(string);
        if (value instanceof Boolean bool)
            return bool.booleanValue() ? JsonValue.TRUE : JsonValue.FALSE;
        if (value instanceof Number number)
            return Json.createValue(number instanceof BigDecimal decimal ? decimal : new BigDecimal(number.toString()));
        if (value instanceof Map<?, ?> map) {
            var builder = Json.createObjectBuilder();
            map.forEach((key, item) -> builder.add((String) key, toJsonValueNode(item)));
            return builder.build();
        }
        if (value instanceof List<?> list) {
            var builder = Json.createArrayBuilder();
            list.forEach(item -> builder.add(toJsonValueNode(item)));
            return builder.build();
        }
        return Json.createValue(String.valueOf(value));
    }
}
