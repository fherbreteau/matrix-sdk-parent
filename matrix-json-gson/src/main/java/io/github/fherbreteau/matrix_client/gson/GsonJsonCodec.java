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
        if (node == null || node.isJsonNull()) {
            if (type == PushValue.class)
                return new PushValue.NullValue();
            if (type == IdentityServer.BaseUrl.class)
                return IdentityServer.BaseUrl.NoIdentityServer.class.getDeclaredConstructor().newInstance();
            return null;
        }
        if (type instanceof ParameterizedType p) {
            Type raw = p.getRawType();
            Type[] args = p.getActualTypeArguments();
            if (raw == List.class || raw == Collection.class) {
                if (!node.isJsonArray())
                    throw new IllegalArgumentException("Expected a JSON array");
                List<Object> list = new ArrayList<>();
                for (JsonElement item : node.getAsJsonArray())
                    list.add(convert(item, args[0]));
                return List.copyOf(list);
            }
            if (raw == Map.class) {
                if (!node.isJsonObject())
                    throw new IllegalArgumentException("Expected a JSON object");
                Map<Object, Object> map = new LinkedHashMap<>();
                for (var entry : node.getAsJsonObject().entrySet())
                    map.put(convert(gson.toJsonTree(entry.getKey()), args[0]), convert(entry.getValue(), args[1]));
                return map;
            }
            return gson.fromJson(node, type);
        }
        if (!(type instanceof Class<?> c))
            throw new IllegalArgumentException("Unsupported reflective target type");
        if (c == Object.class)
            return toJava(node);
        if (c == String.class) {
            if (!node.isJsonPrimitive() || !node.getAsJsonPrimitive().isString())
                throw new IllegalArgumentException("Expected a string");
            return node.getAsString();
        }
        if (c == boolean.class || c == Boolean.class)
            return node.getAsBoolean();
        if (c == int.class || c == Integer.class)
            return integer(node).intValueExact();
        if (c == long.class || c == Long.class)
            return integer(node).longValueExact();
        if (c == short.class || c == Short.class)
            return integer(node).shortValueExact();
        if (c == byte.class || c == Byte.class)
            return integer(node).byteValueExact();
        if (c == float.class || c == Float.class)
            return node.getAsFloat();
        if (c == double.class || c == Double.class)
            return node.getAsDouble();
        if (c == BigInteger.class)
            return integer(node).toBigIntegerExact();
        if (c == BigDecimal.class)
            return node.getAsBigDecimal();
        if (c == URI.class)
            return URI.create(node.getAsString());
        if (c == Instant.class)
            return node.getAsJsonPrimitive().isNumber() ? Instant.ofEpochMilli(integer(node).longValueExact())
                    : Instant.parse(node.getAsString());
        if (c == Duration.class) {
            String s = node.getAsString();
            try {
                return Duration.ofMillis(Long.parseLong(s));
            } catch (NumberFormatException e) {
                return Duration.parse(s);
            }
        }
        if (c.isEnum()) {
            String s = node.getAsString();
            for (Object o : c.getEnumConstants())
                if (((Enum<?>) o).toString().equals(s))
                    return o;
            throw new IllegalArgumentException("Unknown enum value");
        }
        if (c == CallVersion.class)
            return node.getAsJsonPrimitive().isNumber() ? new CallVersion.IntegerVersion(integer(node).longValueExact())
                    : new CallVersion.StringVersion(node.getAsString());
        if (c == PushValue.class) {
            var p = node.getAsJsonPrimitive();
            if (p.isString())
                return new PushValue.StringValue(p.getAsString());
            if (p.isBoolean())
                return new PushValue.BooleanValue(p.getAsBoolean());
            if (p.isNumber())
                return new PushValue.IntegerValue(integer(node).intValueExact());
            throw new IllegalArgumentException("Unsupported push value");
        }
        if (c == IdentityServer.BaseUrl.class)
            return new IdentityServer.BaseUrl.Url(URI.create(node.getAsString()));
        if (c == RoomAlias.class && node.getAsString().isEmpty())
            return null;
        if (c.isRecord() && node.isJsonPrimitive() && node.getAsJsonPrimitive().isString()) {
            var components = c.getRecordComponents();
            if (components.length == 1 && components[0].getType() == String.class) {
                Constructor<?> constructor = c.getDeclaredConstructor(String.class);
                if (!constructor.canAccess(null))
                    constructor.setAccessible(true);
                return constructor.newInstance(node.getAsString());
            }
        }
        if (c.isArray()) {
            int n = node.getAsJsonArray().size();
            Object a = Array.newInstance(c.getComponentType(), n);
            for (int i = 0; i < n; i++)
                Array.set(a, i, convert(node.getAsJsonArray().get(i), c.getComponentType()));
            return a;
        }
        if ((Map.class.isAssignableFrom(c) || List.class.isAssignableFrom(c)))
            return toJava(node);
        if (c.isRecord() && node.isJsonObject())
            return convertRecord(node.getAsJsonObject(), c);
        if (c.isSealed() && node.isJsonObject() && c.getPermittedSubclasses().length == 1)
            return convertRecord(node.getAsJsonObject(), c.getPermittedSubclasses()[0]);
        return gson.fromJson(node, c);
    }

    private BigDecimal integer(JsonElement node) {
        return new BigDecimal(node.getAsBigDecimal().toBigIntegerExact());
    }

    private Object convertRecord(JsonObject object, Class<?> type) throws ReflectiveOperationException {
        var components = type.getRecordComponents();
        Class<?>[] types = new Class<?>[components.length];
        Object[] args = new Object[components.length];
        Set<String> used = new HashSet<>();
        List<Integer> extras = new ArrayList<>();
        for (int i = 0; i < components.length; i++) {
            var c = components[i];
            types[i] = c.getType();
            if (c.getName().equals(OTHER) || c.getName().equals(OTHER_PROPERTIES)) {
                extras.add(i);
                continue;
            }
            String wire = explicit(c.getName());
            if (wire == null)
                wire = wireName(c.getName());
            JsonElement field = object.has(wire) ? object.get(wire) : object.get(c.getName());
            if (field != null) {
                used.add(wire);
                used.add(c.getName());
            }
            args[i] = convert(field, c.getGenericType());
        }
        if (!extras.isEmpty()) {
            Map<String, Object> extra = new LinkedHashMap<>();
            for (var e : object.entrySet())
                if (!used.contains(e.getKey()))
                    extra.put(e.getKey(), toJava(e.getValue()));
            for (int i : extras)
                args[i] = extra;
        }
        Constructor<?> ctor = type.getDeclaredConstructor(types);
        if (!ctor.canAccess(null))
            ctor.setAccessible(true);
        return ctor.newInstance(args);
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
        if (v instanceof UserId || v instanceof RoomId || v instanceof EventId || v instanceof DeviceId
                || v instanceof RoomAlias || v instanceof RoomIdOrAlias)
            return v.toString();
        if (v instanceof Duration d)
            return d.toMillis();
        if (v instanceof Enum<?> e)
            return e.toString();
        if (v instanceof Map<?, ?> m) {
            Map<String, Object> r = new LinkedHashMap<>();
            for (var e : m.entrySet()) {
                if (!(e.getKey() instanceof String))
                    throw new IllegalArgumentException("JSON object keys must be strings");
                r.put((String) e.getKey(), toJsonValue(e.getValue()));
            }
            return r;
        }
        if (v instanceof Iterable<?> it) {
            List<Object> r = new ArrayList<>();
            it.forEach(x -> r.add(toJsonValue(x)));
            return r;
        }
        if (v.getClass().isArray()) {
            List<Object> r = new ArrayList<>();
            for (int i = 0; i < Array.getLength(v); i++)
                r.add(toJsonValue(Array.get(v, i)));
            return r;
        }
        if (v.getClass().isRecord()) {
            var cs = v.getClass().getRecordComponents();
            try {
                if (cs.length == 1 && cs[0].getType() == String.class && !cs[0].getName().equals(OTHER_PROPERTIES))
                    return cs[0].getAccessor().invoke(v);
                Map<String, Object> r = new LinkedHashMap<>(), extra = Map.of();
                for (var c : cs) {
                    Object x = c.getAccessor().invoke(v);
                    if (c.getName().equals(OTHER) || c.getName().equals(OTHER_PROPERTIES)) {
                        if (x != null)
                            extra = (Map<String, Object>) x;
                    } else {
                        String k = explicit(c.getName());
                        r.put(k == null ? wireName(c.getName()) : k, toJsonValue(x));
                    }
                }
                extra.forEach((k, x) -> r.put(k, toJsonValue(x)));
                return r;
            } catch (ReflectiveOperationException e) {
                throw new IllegalArgumentException(e);
            }
        }
        throw new IllegalArgumentException("Unsupported JSON value type: " + v.getClass().getName());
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
