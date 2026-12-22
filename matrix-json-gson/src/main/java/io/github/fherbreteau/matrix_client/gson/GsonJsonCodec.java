package io.github.fherbreteau.matrix_client.gson;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import io.github.fherbreteau.matrix_client.core.codec.CanonicalJsonWriter;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.call.CallVersion;
import io.github.fherbreteau.matrix_client.model.push.PushValue;

/** Gson implementation of the SDK's JSON codec SPI. */
public final class GsonJsonCodec implements JsonCodec {

    private static final String OTHER = "other";
    private static final String OTHER_PROPERTIES = "otherProperties";
    private final Gson gson = new GsonBuilder().serializeNulls().create();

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
            return cast(convert(JsonParser.parseString(json), type.type()));
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw CodecMatrixException.deserializationException("Could not deserialize JSON value", e);
        }
    }

    @Override
    public <T> T deserialize(byte[] json, TypeRef<T> type) {
        Objects.requireNonNull(json, "json");
        Objects.requireNonNull(type, "type");
        return deserialize(new String(json, StandardCharsets.UTF_8), type);
    }

    @SuppressWarnings("unchecked")
    private <T> T cast(Object value) {
        return (T) value;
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

    private Object convert(JsonElement node, Type type) throws ReflectiveOperationException {
        if (node == null || node.isJsonNull())
            return convertNull(type);
        if (type instanceof ParameterizedType p)
            return convertParameterized(node, p);
        if (!(type instanceof Class<?> c))
            throw new IllegalArgumentException("Unsupported reflective target type");
        return convertClass(node, c);
    }

    private Object convertNull(Type type) throws ReflectiveOperationException {
        if (type == PushValue.class)
            return new PushValue.NullValue();
        if (type == IdentityServer.BaseUrl.class)
            return IdentityServer.BaseUrl.NoIdentityServer.class.getDeclaredConstructor().newInstance();
        return null;
    }

    private Object convertParameterized(JsonElement node, ParameterizedType parameterized)
            throws ReflectiveOperationException {
        Type raw = parameterized.getRawType();
        Type[] arguments = parameterized.getActualTypeArguments();
        if (raw == List.class || raw == Collection.class)
            return convertCollection(node, arguments[0]);
        if (raw == Map.class)
            return convertMap(node, arguments[0], arguments[1]);
        return gson.fromJson(node, parameterized);
    }

    private List<Object> convertCollection(JsonElement node, Type elementType) throws ReflectiveOperationException {
        if (!node.isJsonArray())
            throw new IllegalArgumentException("Expected a JSON array");
        List<Object> values = new ArrayList<>();
        for (JsonElement item : node.getAsJsonArray())
            values.add(convert(item, elementType));
        return List.copyOf(values);
    }

    private Map<Object, Object> convertMap(JsonElement node, Type keyType, Type valueType)
            throws ReflectiveOperationException {
        if (!node.isJsonObject())
            throw new IllegalArgumentException("Expected a JSON object");
        Map<Object, Object> values = new LinkedHashMap<>();
        for (var entry : node.getAsJsonObject().entrySet())
            values.put(convert(gson.toJsonTree(entry.getKey()), keyType), convert(entry.getValue(), valueType));
        return values;
    }

    private Object convertClass(JsonElement node, Class<?> type) throws ReflectiveOperationException {
        if (type == Object.class)
            return toJava(node);
        if (type == String.class)
            return stringValue(node);
        if (type == boolean.class || type == Boolean.class)
            return node.getAsBoolean();
        if (type == int.class || type == Integer.class)
            return integer(node).intValueExact();
        if (type == long.class || type == Long.class)
            return integer(node).longValueExact();
        if (type == short.class || type == Short.class)
            return integer(node).shortValueExact();
        if (type == byte.class || type == Byte.class)
            return integer(node).byteValueExact();
        if (type == float.class || type == Float.class)
            return node.getAsFloat();
        if (type == double.class || type == Double.class)
            return node.getAsDouble();
        if (type == BigInteger.class)
            return integer(node).toBigIntegerExact();
        if (type == BigDecimal.class)
            return node.getAsBigDecimal();
        if (type == URI.class)
            return URI.create(node.getAsString());
        if (type == Instant.class)
            return convertInstant(node);
        if (type == Duration.class)
            return convertDuration(node);
        if (type.isEnum())
            return convertEnum(node, type);
        if (type == CallVersion.class)
            return convertCallVersion(node);
        if (type == PushValue.class)
            return convertPushValue(node);
        if (type == IdentityServer.BaseUrl.class)
            return new IdentityServer.BaseUrl.Url(URI.create(node.getAsString()));
        if (type == RoomAlias.class && node.getAsString().isEmpty())
            return null;
        if (type.isRecord() && node.isJsonPrimitive() && node.getAsJsonPrimitive().isString())
            return convertScalarRecord(node, type);
        if (type.isArray())
            return convertArray(node, type.getComponentType());
        if (Map.class.isAssignableFrom(type) || List.class.isAssignableFrom(type))
            return toJava(node);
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

    private Instant convertInstant(JsonElement node) {
        return node.getAsJsonPrimitive().isNumber() ? Instant.ofEpochMilli(integer(node).longValueExact())
                : Instant.parse(node.getAsString());
    }

    private Duration convertDuration(JsonElement node) {
        String value = node.getAsString();
        try {
            return Duration.ofMillis(Long.parseLong(value));
        } catch (NumberFormatException exception) {
            return Duration.parse(value);
        }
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
        return node.getAsJsonPrimitive().isNumber() ? new CallVersion.IntegerVersion(integer(node).longValueExact())
                : new CallVersion.StringVersion(node.getAsString());
    }

    private PushValue convertPushValue(JsonElement node) {
        var primitive = node.getAsJsonPrimitive();
        if (primitive.isString())
            return new PushValue.StringValue(primitive.getAsString());
        if (primitive.isBoolean())
            return new PushValue.BooleanValue(primitive.getAsBoolean());
        if (primitive.isNumber())
            return new PushValue.IntegerValue(integer(node).intValueExact());
        throw new IllegalArgumentException("Unsupported push value");
    }

    @SuppressWarnings("java:S3011")
    private Object convertScalarRecord(JsonElement node, Class<?> type) throws ReflectiveOperationException {
        var components = type.getRecordComponents();
        if (components.length != 1 || components[0].getType() != String.class)
            return gson.fromJson(node, type);
        Constructor<?> constructor = type.getDeclaredConstructor(String.class);
        if (!constructor.canAccess(null))
            constructor.setAccessible(true);
        return constructor.newInstance(node.getAsString());
    }

    private Object convertArray(JsonElement node, Class<?> componentType) throws ReflectiveOperationException {
        int size = node.getAsJsonArray().size();
        Object array = Array.newInstance(componentType, size);
        for (int index = 0; index < size; index++)
            Array.set(array, index, convert(node.getAsJsonArray().get(index), componentType));
        return array;
    }

    private BigDecimal integer(JsonElement node) {
        return new BigDecimal(node.getAsBigDecimal().toBigIntegerExact());
    }

    @SuppressWarnings("java:S3011")
    private Object convertRecord(JsonObject object, Class<?> type) throws ReflectiveOperationException {
        var components = type.getRecordComponents();
        Class<?>[] parameterTypes = new Class<?>[components.length];
        Object[] arguments = new Object[components.length];
        Set<String> consumed = new HashSet<>();
        List<Integer> extrasIndexes = new ArrayList<>();
        for (int index = 0; index < components.length; index++) {
            var component = components[index];
            parameterTypes[index] = component.getType();
            if (isExtrasComponent(component.getName())) {
                extrasIndexes.add(index);
            } else {
                arguments[index] = convertRecordComponent(object, component, consumed);
            }
        }
        assignExtras(object, arguments, extrasIndexes, consumed);
        Constructor<?> constructor = type.getDeclaredConstructor(parameterTypes);
        if (!constructor.canAccess(null))
            constructor.setAccessible(true);
        return constructor.newInstance(arguments);
    }

    private boolean isExtrasComponent(String name) {
        return name.equals(OTHER) || name.equals(OTHER_PROPERTIES);
    }

    private Object convertRecordComponent(JsonObject object, java.lang.reflect.RecordComponent component,
            Set<String> consumed) throws ReflectiveOperationException {
        String wireName = explicit(component.getName());
        if (wireName == null)
            wireName = wireName(component.getName());
        JsonElement field = object.has(wireName) ? object.get(wireName) : object.get(component.getName());
        if (field != null) {
            consumed.add(wireName);
            consumed.add(component.getName());
        }
        return convert(field, component.getGenericType());
    }

    private void assignExtras(JsonObject object, Object[] arguments, List<Integer> extrasIndexes,
            Set<String> consumed) {
        if (extrasIndexes.isEmpty())
            return;
        Map<String, Object> extras = new LinkedHashMap<>();
        for (var entry : object.entrySet()) {
            if (!consumed.contains(entry.getKey()))
                extras.put(entry.getKey(), toJava(entry.getValue()));
        }
        for (int index : extrasIndexes)
            arguments[index] = extras;
    }

    private Object toJava(JsonElement n) {
        if (n == null || n.isJsonNull())
            return null;
        if (n.isJsonObject()) {
            Map<String, Object> m = new LinkedHashMap<>();
            n.getAsJsonObject().entrySet().forEach(e -> m.put(e.getKey(), toJava(e.getValue())));
            return m;
        }
        if (n.isJsonArray()) {
            List<Object> l = new ArrayList<>();
            n.getAsJsonArray().forEach(e -> l.add(toJava(e)));
            return l;
        }
        var p = n.getAsJsonPrimitive();
        if (p.isBoolean())
            return p.getAsBoolean();
        if (p.isNumber())
            return p.getAsNumber();
        return p.getAsString();
    }

    private Object toJsonValue(Object v) {
        if (v == null || v instanceof String || v instanceof Boolean || v instanceof Number)
            return v;
        if (v instanceof URI || v instanceof Instant)
            return v.toString();
        if (isIdentifier(v))
            return v.toString();
        if (v instanceof Duration duration)
            return duration.toMillis();
        if (v instanceof ProtocolEnumValue enumValue)
            return enumValue.wireValue();
        if (v instanceof Enum<?> enumValue)
            return enumValue.toString();
        if (v instanceof Map<?, ?> map)
            return toJsonMap(map);
        if (v instanceof Iterable<?> iterable)
            return toJsonIterable(iterable);
        if (v.getClass().isArray())
            return toJsonArray(v);
        if (v.getClass().isRecord())
            return toJsonRecord(v);
        throw new IllegalArgumentException("Unsupported JSON value type: " + v.getClass().getName());
    }

    private boolean isIdentifier(Object value) {
        return value instanceof UserId || value instanceof RoomId || value instanceof EventId
                || value instanceof DeviceId || value instanceof RoomAlias || value instanceof RoomIdOrAlias;
    }

    private Map<String, Object> toJsonMap(Map<?, ?> map) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (var entry : map.entrySet()) {
            if (!(entry.getKey() instanceof String key))
                throw new IllegalArgumentException("JSON object keys must be strings");
            result.put(key, toJsonValue(entry.getValue()));
        }
        return result;
    }

    private List<Object> toJsonIterable(Iterable<?> iterable) {
        List<Object> result = new ArrayList<>();
        iterable.forEach(item -> result.add(toJsonValue(item)));
        return result;
    }

    private List<Object> toJsonArray(Object array) {
        List<Object> result = new ArrayList<>();
        for (int index = 0; index < Array.getLength(array); index++)
            result.add(toJsonValue(Array.get(array, index)));
        return result;
    }

    @SuppressWarnings({ "java:S3011", "unchecked" })
    private Object toJsonRecord(Object value) {
        var components = value.getClass().getRecordComponents();
        try {
            if (components.length == 1 && components[0].getType() == String.class
                    && !components[0].getName().equals(OTHER_PROPERTIES))
                return components[0].getAccessor().invoke(value);
            Map<String, Object> properties = new LinkedHashMap<>();
            Map<String, Object> extras = Map.of();
            for (var component : components) {
                Object componentValue = component.getAccessor().invoke(value);
                if (isExtrasComponent(component.getName())) {
                    if (componentValue != null)
                        extras = (Map<String, Object>) componentValue;
                } else {
                    String key = explicit(component.getName());
                    properties.put(key == null ? wireName(component.getName()) : key, toJsonValue(componentValue));
                }
            }
            for (var entry : extras.entrySet())
                properties.put(entry.getKey(), toJsonValue(entry.getValue()));
            return properties;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException(exception);
        }
    }

    private String explicit(String n) {
        return switch (n) {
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

    private String wireName(String n) {
        if (n.startsWith("m_") || n.equals("userid") || n.equals("mTz") || n.equals("mTopic") || n.startsWith("sdp"))
            return n;
        StringBuilder b = new StringBuilder();
        for (char c : n.toCharArray()) {
            if (Character.isUpperCase(c))
                b.append('_').append(Character.toLowerCase(c));
            else
                b.append(c);
        }
        return b.toString();
    }
}
