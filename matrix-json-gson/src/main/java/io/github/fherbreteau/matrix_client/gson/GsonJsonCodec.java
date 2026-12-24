package io.github.fherbreteau.matrix_client.gson;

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

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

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

/**
 * Gson implementation of the SDK's JSON codec SPI.
 *
 * <p>
 * The codec is safe to share between threads after construction. It has no Matrix specification counterpart.
 */
public final class GsonJsonCodec implements JsonCodec {

    private final Gson gson = new GsonBuilder().serializeNulls().create();

    /**
     * Creates a codec with the module's default Gson configuration, for {@link java.util.ServiceLoader} use.
     */
    public GsonJsonCodec() {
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
    public <T> T deserialize(String json, TypeRef<T> type) {
        Objects.requireNonNull(json, "json");
        Objects.requireNonNull(type, "type");
        try {
            JsonElement root = JsonParser.parseString(json);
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
        Objects.requireNonNull(type, "type");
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
            return CanonicalJsonWriter.write(toJsonValue(value), mode);
        } catch (CodecMatrixException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw CodecMatrixException.serializationException("Could not serialize JSON value", exception);
        }
    }

    private Object convert(JsonElement node, Type type) throws ReflectiveOperationException {
        if (node == null || node.isJsonNull())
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

    private Object convertClass(JsonElement node, Class<?> type) throws ReflectiveOperationException {
        if (type == Object.class)
            return toNeutral(node);
        if (type == String.class)
            return stringValue(node);
        if (type == boolean.class || type == Boolean.class)
            return ModelJsonMapper.convertScalar(toNeutral(node), type, this::convertNeutral);
        if (ModelJsonMapper.isIntegerType(type) || type == java.math.BigInteger.class || type == BigDecimal.class)
            return ModelJsonMapper.convertScalar(toNeutral(node), type, this::convertNeutral);
        if (type == float.class || type == Float.class)
            return decimal(node).floatValue();
        if (type == double.class || type == Double.class)
            return decimal(node).doubleValue();
        if (type == URI.class)
            return URI.create(stringValue(node));
        if (type == Instant.class)
            return node.isJsonPrimitive() && node.getAsJsonPrimitive().isNumber() ? Instant.ofEpochMilli(
                    ModelJsonMapper.exactInteger(toNeutral(node), Long.MIN_VALUE, Long.MAX_VALUE).longValueExact())
                    : Instant.parse(stringValue(node));
        if (type == Duration.class)
            return node.isJsonPrimitive() && node.getAsJsonPrimitive().isNumber() ? Duration.ofMillis(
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
        if (type == RoomAlias.class && node.isJsonPrimitive() && node.getAsJsonPrimitive().isString()
                && node.getAsString().isEmpty())
            return null;
        if (type.isRecord() && node.isJsonPrimitive() && node.getAsJsonPrimitive().isString())
            return convertScalarRecord(node, type);
        if (type.isArray() && node.isJsonArray())
            return convertArray(node.getAsJsonArray(), type.getComponentType());
        if (Map.class.isAssignableFrom(type) || List.class.isAssignableFrom(type))
            return toNeutral(node);
        if (type.isRecord() && node.isJsonObject())
            return convertRecord(node.getAsJsonObject(), type);
        if (type.isSealed() && node.isJsonObject() && type.getPermittedSubclasses().length == 1)
            return convertRecord(node.getAsJsonObject(), type.getPermittedSubclasses()[0]);
        return gson.fromJson(node, type);
    }

    private String stringValue(JsonElement node) {
        if (!node.isJsonPrimitive() || !node.getAsJsonPrimitive().isString())
            throw new IllegalArgumentException("Expected a string");
        return node.getAsString();
    }

    private BigDecimal decimal(JsonElement node) {
        if (!node.isJsonPrimitive() || !node.getAsJsonPrimitive().isNumber())
            throw new IllegalArgumentException("Expected a number");
        return node.getAsBigDecimal();
    }

    private Object convertEnum(JsonElement node, Class<?> type) {
        if (!node.isJsonPrimitive() || !node.getAsJsonPrimitive().isString())
            throw new IllegalArgumentException("Expected an enum identifier string");
        String value = node.getAsString();
        for (Object constant : type.getEnumConstants()) {
            if (((ProtocolEnumValue) constant).wireValue().equals(value))
                return constant;
        }
        throw new IllegalArgumentException("Unknown enum value");
    }

    private CallVersion convertCallVersion(JsonElement node) {
        if (node.isJsonPrimitive() && node.getAsJsonPrimitive().isNumber())
            return new CallVersion.IntegerVersion(
                    ModelJsonMapper.exactInteger(toNeutral(node), null, null).longValueExact());
        return new CallVersion.StringVersion(stringValue(node));
    }

    private PushValue convertPushValue(JsonElement node) {
        JsonPrimitive primitive = node.getAsJsonPrimitive();
        if (primitive.isString())
            return new PushValue.StringValue(primitive.getAsString());
        if (primitive.isBoolean())
            return new PushValue.BooleanValue(primitive.getAsBoolean());
        if (primitive.isNumber())
            return new PushValue.IntegerValue(
                    ModelJsonMapper.exactInteger(toNeutral(node), null, null).longValueExact());
        throw new IllegalArgumentException("Unsupported push value");
    }

    @SuppressWarnings("java:S3011")
    private Object convertScalarRecord(JsonElement node, Class<?> type) throws ReflectiveOperationException {
        var components = type.getRecordComponents();
        if (components.length == 1 && components[0].getType() == String.class
                && ModelJsonMapper.isIdentifierRecord(type)) {
            Constructor<?> constructor = type.getDeclaredConstructor(String.class);
            if (!constructor.canAccess(null))
                constructor.setAccessible(true);
            return constructor.newInstance(node.getAsString());
        }
        return gson.fromJson(node, type);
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
            JsonElement node = gson.toJsonTree(value);
            if (type instanceof Class<?> targetClass && targetClass.isRecord() && node.isJsonPrimitive()
                    && node.getAsJsonPrimitive().isString())
                return convertScalarRecord(node, targetClass);
            return convert(node, type);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException(exception);
        }
    }

    private Map<String, Object> toNeutralMap(JsonObject object) {
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        object.entrySet().forEach(entry -> result.put(entry.getKey(), toNeutral(entry.getValue())));
        return result;
    }

    private Object toNeutral(JsonElement node) {
        return ModelJsonMapper.toNeutralJsonValue(node, GSON_TREE_ADAPTER);
    }

    private static final ModelJsonMapper.JsonTreeAdapter<JsonElement> GSON_TREE_ADAPTER = ModelJsonMapper
            .jsonTreeAdapter(node -> node == null || node.isJsonNull(), JsonElement::isJsonObject,
                    JsonElement::isJsonArray, node -> node.isJsonPrimitive() && node.getAsJsonPrimitive().isString(),
                    node -> node.isJsonPrimitive() && node.getAsJsonPrimitive().isBoolean(),
                    node -> node.isJsonPrimitive() && node.getAsJsonPrimitive().isNumber()
                            && isIntegral(node.getAsJsonPrimitive()),
                    node -> node.isJsonPrimitive() && node.getAsJsonPrimitive().isNumber()
                            && !isIntegral(node.getAsJsonPrimitive()),
                    node -> node.getAsJsonPrimitive().getAsString(), node -> node.getAsJsonPrimitive().getAsBoolean(),
                    node -> node.getAsJsonPrimitive().getAsBigInteger(), JsonElement::getAsBigDecimal,
                    node -> node.getAsJsonObject().entrySet(), GsonJsonCodec::arrayElements);

    private static boolean isIntegral(JsonPrimitive primitive) {
        String text = primitive.getAsString();
        return text.indexOf('.') < 0 && text.indexOf('e') < 0 && text.indexOf('E') < 0;
    }

    private static Iterable<JsonElement> arrayElements(JsonElement node) {
        List<JsonElement> values = new ArrayList<>(node.getAsJsonArray().size());
        node.getAsJsonArray().forEach(values::add);
        return values;
    }

    private Object toJsonValue(Object value) {
        return ModelJsonMapper.toJsonValue(value);
    }
}
