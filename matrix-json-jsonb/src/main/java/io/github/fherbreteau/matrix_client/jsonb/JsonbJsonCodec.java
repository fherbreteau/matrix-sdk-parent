package io.github.fherbreteau.matrix_client.jsonb;

import java.io.StringReader;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import io.github.fherbreteau.matrix_client.core.codec.CanonicalJsonWriter;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.ModelJsonMapper;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;
import jakarta.json.Json;
import jakarta.json.JsonArray;
import jakarta.json.JsonNumber;
import jakarta.json.JsonObject;
import jakarta.json.JsonString;
import jakarta.json.JsonValue;
import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;
import jakarta.json.bind.JsonbConfig;

/** JSON-B implementation of the SDK JSON codec SPI. */
public final class JsonbJsonCodec implements JsonCodec {

    private static final String OTHER = "other";
    private static final String OTHER_PROPERTIES = "otherProperties";

    private final Jsonb jsonb;

    /** Creates a codec using the module's standard wire naming convention. */
    public JsonbJsonCodec() {
        jsonb = JsonbBuilder.create(new JsonbConfig().withPropertyNamingStrategy("LOWER_CASE_WITH_UNDERSCORES"));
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
            JsonValue jsonValue;
            try (var reader = Json.createReader(new StringReader(json))) {
                jsonValue = reader.readValue();
            }
            @SuppressWarnings("unchecked")
            T value = (T) convert(jsonValue, type.type());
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
        if (node == JsonValue.NULL) {
            return null;
        }
        if (type instanceof Class<?> target) {
            if (target == Object.class)
                return toJavaValue(node);
            if (target == String.class)
                return ((JsonString) node).getString();
            if (target == Integer.class || target == int.class)
                return ((JsonNumber) node).intValueExact();
            if (target == Long.class || target == long.class)
                return ((JsonNumber) node).longValueExact();
            if (target == Boolean.class || target == boolean.class)
                return node == JsonValue.TRUE;
            if (target == Double.class || target == double.class)
                return ((JsonNumber) node).doubleValue();
            if (target == Float.class || target == float.class)
                return (float) ((JsonNumber) node).doubleValue();
            if (target.isEnum())
                return convertEnum(node, target);
            if (target.isRecord() && node.getValueType() == JsonValue.ValueType.STRING)
                return convertScalarRecord(node, target);
            if (target.isRecord() && node instanceof JsonObject object)
                return convertRecord(object, target);
            return jsonb.fromJson(node.toString(), target);
        }
        if (type instanceof ParameterizedType parameterized) {
            Type raw = parameterized.getRawType();
            Type[] args = parameterized.getActualTypeArguments();
            if ((raw == List.class || raw == Collection.class || raw == Iterable.class)
                    && node instanceof JsonArray array) {
                List<Object> values = new ArrayList<>();
                for (JsonValue item : array)
                    values.add(convert(item, args[0]));
                return values;
            }
            if (raw == Set.class && node instanceof JsonArray array) {
                Set<Object> values = new LinkedHashSet<>();
                for (JsonValue item : array)
                    values.add(convert(item, args[0]));
                return values;
            }
            if (raw == Map.class && node instanceof JsonObject object) {
                Map<String, Object> values = new LinkedHashMap<>();
                object.forEach((key, value) -> {
                    try {
                        values.put(key, convert(value, args[1]));
                    } catch (ReflectiveOperationException exception) {
                        throw new IllegalArgumentException(exception);
                    }
                });
                return values;
            }
            if (raw instanceof Class<?> rawClass && rawClass.isRecord() && node instanceof JsonObject object) {
                Map<String, Object> neutral = new LinkedHashMap<>();
                object.forEach((key, value) -> neutral.put(key, toJavaValue(value)));
                return ModelJsonMapper.fromJsonRecord(neutral, rawClass, (value, targetType) -> {
                    try {
                        return convert(toJsonValueNode(value), targetType);
                    } catch (ReflectiveOperationException exception) {
                        throw new IllegalArgumentException(exception);
                    }
                });
            }
        }
        throw new IllegalArgumentException("Unsupported target type");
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

    private Object convertScalarRecord(JsonValue node, Class<?> target) throws ReflectiveOperationException {
        var components = target.getRecordComponents();
        if (components.length == 1 && components[0].getType() == String.class
                && ModelJsonMapper.isIdentifierRecord(target))
            return target.getDeclaredConstructor(String.class).newInstance(((JsonString) node).getString());
        return jsonb.fromJson(node.toString(), target);
    }

    @SuppressWarnings("java:S3011")
    private Object convertRecord(JsonObject object, Class<?> target) throws ReflectiveOperationException {
        var components = target.getRecordComponents();
        Class<?>[] parameterTypes = new Class<?>[components.length];
        Object[] arguments = new Object[components.length];
        Map<String, Object> extras = new LinkedHashMap<>();
        for (int index = 0; index < components.length; index++) {
            var component = components[index];
            parameterTypes[index] = component.getType();
            if (isExtras(component.getName()))
                continue;
            String wire = ModelJsonMapper.explicitWireName(component.getName());
            if (wire == null)
                wire = ModelJsonMapper.toWireName(component.getName());
            JsonValue field = object.get(wire);
            if (field == null)
                field = object.get(component.getName());
            if (field != null)
                arguments[index] = convert(field, component.getGenericType());
        }
        for (var entry : object.entrySet()) {
            if (!isKnownProperty(entry.getKey(), components))
                extras.put(entry.getKey(), toJavaValue(entry.getValue()));
        }
        for (int index = 0; index < components.length; index++) {
            if (isExtras(components[index].getName()))
                arguments[index] = extras;
        }
        var constructor = target.getDeclaredConstructor(parameterTypes);
        if (!constructor.canAccess(null))
            constructor.setAccessible(true);
        return constructor.newInstance(arguments);
    }

    private boolean isExtras(String name) {
        return name.equals(OTHER_PROPERTIES) || name.equals(OTHER);
    }

    private boolean isKnownProperty(String key, RecordComponent[] components) {
        for (var component : components) {
            String wire = ModelJsonMapper.explicitWireName(component.getName());
            if (wire == null)
                wire = ModelJsonMapper.toWireName(component.getName());
            if (key.equals(wire) || key.equals(component.getName()))
                return true;
        }
        return false;
    }

    private JsonValue toJsonValueNode(Object value) {
        if (value == null)
            return JsonValue.NULL;
        if (value instanceof String string)
            return Json.createValue(string);
        if (value instanceof Boolean bool)
            return bool.booleanValue() ? JsonValue.TRUE : JsonValue.FALSE;
        if (value instanceof Number number)
            return Json.createValue(number instanceof java.math.BigDecimal decimal ? decimal
                    : new java.math.BigDecimal(number.toString()));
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

    private Object toJavaValue(JsonValue value) {
        return switch (value.getValueType()) {
        case NULL -> null;
        case TRUE -> true;
        case FALSE -> false;
        case STRING -> ((JsonString) value).getString();
        case NUMBER -> {
            JsonNumber number = (JsonNumber) value;
            yield number.isIntegral() ? number.bigIntegerValue() : number.bigDecimalValue();
        }
        case ARRAY -> {
            JsonArray array = (JsonArray) value;
            List<Object> values = new ArrayList<>(array.size());
            array.forEach(item -> values.add(toJavaValue(item)));
            yield values;
        }
        case OBJECT -> {
            JsonObject object = (JsonObject) value;
            Map<String, Object> values = new LinkedHashMap<>();
            object.forEach((key, item) -> values.put(key, toJavaValue(item)));
            yield values;
        }
        };
    }
}
