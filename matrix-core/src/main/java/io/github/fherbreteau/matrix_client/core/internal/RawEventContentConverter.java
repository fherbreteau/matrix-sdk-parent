package io.github.fherbreteau.matrix_client.core.internal;

import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import io.github.fherbreteau.matrix_client.core.codec.ModelJsonMapper;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.state.room.ServerAcl;
import io.github.fherbreteau.matrix_client.model.push.PushValue;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Converts raw JSON-compatible event values into model records without relying on a JSON provider.
 */
public final class RawEventContentConverter {

    private static final String OTHER = "other";
    private static final String OTHER_PROPERTIES = "otherProperties";

    /**
     * Converts an event content map to a model record.
     *
     * @param content the raw content
     * @param type    the target record class
     * @param <T>     target type
     * @return the converted record
     */
    public <T> T convert(Map<String, Object> content, Class<T> type) {
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(type, "type");
        try {
            return type.cast(convertValue(content, type));
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException("Could not construct event content", exception);
        }
    }

    private Object convertValue(Object value, Type target) throws ReflectiveOperationException {
        if (target instanceof ParameterizedType parameterized) {
            if (value == null)
                return null;
            Type raw = parameterized.getRawType();
            Type[] arguments = parameterized.getActualTypeArguments();
            if (raw == List.class || raw == Collection.class) {
                if (!(value instanceof List<?> input)) {
                    throw new IllegalArgumentException("Expected a list");
                }
                List<Object> result = new ArrayList<>(input.size());
                for (Object item : input) {
                    result.add(convertValue(item, arguments[0]));
                }
                return Collections.unmodifiableList(result);
            }
            if (raw == Set.class) {
                if (!(value instanceof Collection<?> input)) {
                    throw new IllegalArgumentException("Expected a collection");
                }
                Set<Object> result = new LinkedHashSet<>();
                for (Object item : input) {
                    result.add(convertValue(item, arguments[0]));
                }
                return Collections.unmodifiableSet(result);
            }
            if (raw == Map.class) {
                if (!(value instanceof Map<?, ?> input)) {
                    throw new IllegalArgumentException("Expected a map");
                }
                Map<Object, Object> result = new LinkedHashMap<>();
                for (Map.Entry<?, ?> entry : input.entrySet()) {
                    result.put(convertValue(entry.getKey(), arguments[0]),
                            convertValue(entry.getValue(), arguments[1]));
                }
                return ModelValues.immutableMap(result);
            }
        }
        if (!(target instanceof Class<?> type)) {
            throw new IllegalArgumentException("Unsupported target type");
        }
        if (value == null) {
            if (type == IdentityServer.BaseUrl.class)
                return nested(type, "NoIdentityServer");
            if (type == PushValue.class)
                return nested(type, "NullValue");
            return null;
        }
        if (type == Object.class) {
            return ModelValues.immutableCopy(value);
        }
        if (type == Map.class && value instanceof Map<?, ?> map) {
            return ModelValues.immutableCopy(map);
        }
        if (type == List.class && value instanceof List<?> list) {
            return ModelValues.immutableCopy(list);
        }
        if (type == Set.class && value instanceof Collection<?> collection) {
            return ModelValues.immutableCopy(new LinkedHashSet<>(collection));
        }
        if (type == IdentityServer.BaseUrl.class && value instanceof String string) {
            return nested(type, "Url", URI.create(string));
        }
        if (type == RoomAlias.class && value instanceof String string && string.isEmpty()) {
            return null;
        }
        if (type.getName().endsWith("CallVersion") && value instanceof Number number) {
            return nested(type, "IntegerVersion", integer(number).longValueExact());
        }
        if (type.getName().endsWith("CallVersion") && value instanceof String string) {
            return nested(type, "StringVersion", string);
        }
        if (type.isSealed() && type != PushValue.class && value instanceof String) {
            throw new IllegalArgumentException("Unknown value for sealed type " + type.getSimpleName());
        }
        if (type == PushValue.class) {
            if (value instanceof String)
                return nested(type, "StringValue", value);
            if (value instanceof Boolean)
                return nested(type, "BooleanValue", value);
            if (value instanceof Number)
                return nested(type, "IntegerValue", integer(value).longValueExact());
            throw new IllegalArgumentException("Unsupported push value");
        }
        if (type == ServerAcl.class) {
            Map<?, ?> values = (Map<?, ?>) value;
            Object allowIpLiterals = values.get("allow_ip_literals");
            if (allowIpLiterals != null && !(allowIpLiterals instanceof Boolean)) {
                Map<String, Object> normalized = new LinkedHashMap<>();
                values.forEach((key, item) -> normalized.put((String) key, item));
                normalized.put("allow_ip_literals", true);
                return convertRecord(normalized, type);
            }
        }
        if (type.isInstance(value) && !type.isRecord() && !type.isEnum() && !type.isSealed() && type != URI.class
                && type != Instant.class && type != Duration.class) {
            return ModelValues.immutableCopy(value);
        }
        if (type == String.class) {
            if (!(value instanceof String))
                throw new IllegalArgumentException("Expected a string");
            return value;
        }
        if (type == RoomAlias.class && value instanceof String string && string.isEmpty()) {
            return null;
        }
        if (type.isRecord() && value instanceof String string) {
            RecordComponent[] components = type.getRecordComponents();
            if (components.length == 1 && components[0].getType() == String.class
                    && ModelJsonMapper.isIdentifierRecord(type)) {
                return type.getDeclaredConstructor(String.class).newInstance(string);
            }
        }
        if (type == Boolean.class || type == boolean.class) {
            if (!(value instanceof Boolean))
                throw new IllegalArgumentException("Expected a boolean");
            return value;
        }
        if (type == Integer.class || type == int.class)
            return integer(value).intValueExact();
        if (type == Long.class || type == long.class)
            return integer(value).longValueExact();
        if (type == Short.class || type == short.class)
            return integer(value).shortValueExact();
        if (type == Byte.class || type == byte.class)
            return integer(value).byteValueExact();
        if (type == Double.class || type == double.class) {
            if (!(value instanceof Number number))
                throw new IllegalArgumentException("Expected a number");
            return number.doubleValue();
        }
        if (type == BigInteger.class)
            return integer(value);
        if (type == BigDecimal.class)
            return decimal(value);
        if (type == URI.class)
            return URI.create(asString(value));
        if (type == Instant.class)
            return value instanceof Number ? Instant.ofEpochMilli(integer(value).longValueExact())
                    : Instant.parse(asString(value));
        if (type == Duration.class)
            return value instanceof Number ? Duration.ofMillis(integer(value).longValueExact())
                    : Duration.parse(asString(value));
        if (type.isEnum()) {
            String identifier = asString(value);
            for (Object constant : type.getEnumConstants()) {
                if (constant instanceof ProtocolEnumValue protocolEnum && protocolEnum.wireValue().equals(identifier)) {
                    return constant;
                }
            }
            throw new IllegalArgumentException("Unknown enum identifier");
        }
        if (type == UserId.class)
            return new UserId(asString(value));
        if (type == RoomId.class)
            return new RoomId(asString(value));
        if (type == EventId.class)
            return new EventId(asString(value));
        if (type == DeviceId.class)
            return new DeviceId(asString(value));
        if (type == RoomAlias.class)
            return asString(value).isEmpty() ? null : new RoomAlias(asString(value));
        if (type == RoomIdOrAlias.class)
            return new RoomIdOrAlias(asString(value));
        if (value instanceof Map<?, ?> map) {
            if (type.isSealed()) {
                Class<?>[] permittedTypes = type.getPermittedSubclasses();
                if (permittedTypes.length == 1 && permittedTypes[0].isRecord()) {
                    return convertRecord(map, permittedTypes[0]);
                }
                throw new IllegalArgumentException("A discriminator is required for " + type.getSimpleName());
            }
            if (type.isRecord())
                return convertRecord(map, type);
        }
        throw new IllegalArgumentException("Value does not fit " + type.getSimpleName());
    }

    private Object convertRecord(Map<?, ?> values, Class<?> type) throws ReflectiveOperationException {
        RecordComponent[] components = type.getRecordComponents();
        Class<?>[] parameterTypes = new Class<?>[components.length];
        Object[] parameters = new Object[components.length];
        Map<String, Object> extras = new LinkedHashMap<>();
        Map<String, Boolean> knownNames = new LinkedHashMap<>();
        for (int i = 0; i < components.length; i++) {
            RecordComponent component = components[i];
            parameterTypes[i] = component.getType();
            if (component.getName().equals(OTHER_PROPERTIES) || component.getName().equals(OTHER))
                continue;
            String wireName = wireName(component.getName());
            knownNames.put(wireName, Boolean.TRUE);
            knownNames.put(component.getName(), Boolean.TRUE);
            boolean present = values.containsKey(wireName) || values.containsKey(component.getName());
            Object field = values.containsKey(wireName) ? values.get(wireName) : values.get(component.getName());
            if (field == null && !present
                    && (component.getName().equals("receipts") || component.getName().equals("rooms"))) {
                field = values;
                if (component.getName().equals("receipts")) {
                    for (Object key : values.keySet()) {
                        if (key instanceof String stringKey)
                            knownNames.put(stringKey, Boolean.TRUE);
                    }
                }
            }
            if (component.getName().equals("allowIpLiterals") && values.containsKey(wireName)
                    && !(field instanceof Boolean)) {
                field = Boolean.TRUE;
            }
            if (component.getName().equals("order") && values.containsKey(wireName) && !validOrder(field)) {
                field = null;
            }
            if (component.getName().equals("alias") && field instanceof String string && string.isEmpty())
                field = null;
            parameters[i] = convertValue(field, component.getGenericType());
        }
        values.forEach((key, value) -> {
            if (key instanceof String stringKey && !knownNames.containsKey(stringKey))
                extras.put(stringKey, ModelValues.immutableCopy(value));
        });
        for (RecordComponent component : components) {
            if (component.getName().equals(OTHER_PROPERTIES) || component.getName().equals(OTHER)) {
                Type generic = component.getGenericType();
                if (generic instanceof ParameterizedType parameterized
                        && parameterized.getActualTypeArguments()[1] != Object.class) {
                    Map<String, Object> typedExtras = new LinkedHashMap<>();
                    for (Map.Entry<String, Object> extra : extras.entrySet()) {
                        typedExtras.put(extra.getKey(),
                                convertValue(extra.getValue(), parameterized.getActualTypeArguments()[1]));
                    }
                    extras.putAll(typedExtras);
                }
            }
        }
        for (int i = 0; i < components.length; i++) {
            if (components[i].getName().equals(OTHER_PROPERTIES) || components[i].getName().equals(OTHER)) {
                Type generic = components[i].getGenericType();
                parameters[i] = convertValue(extras, generic);
            }
        }
        Constructor<?> constructor = type.getDeclaredConstructor(parameterTypes);
        constructor.setAccessible(true);
        return constructor.newInstance(parameters);
    }

    private static String wireName(String name) {
        return switch (name) {
        case "homeServer" -> "m.homeserver";
        case "identityServer" -> "m.identity_server";
        case "matrixImageSize" -> "matrix:image:size";
        case "ogImage" -> "og:image";
        case "mFullyRead" -> "m.fully_read";
        case "mRead" -> "m.read";
        case "m_read" -> "m.read";
        case "mReadPrivate" -> "m.read.private";
        case "m_read_private" -> "m.read.private";
        case "_default" -> "default";
        default -> name.startsWith("m_") || name.equals("userid") || name.equals("mTz") || name.equals("mTopic")
                || name.startsWith("sdp") ? name : name.replaceAll("([A-Z])", "_$1").toLowerCase();
        };
    }

    private static boolean validOrder(Object value) {
        return value instanceof String order && order.length() <= 50
                && order.chars().allMatch(character -> character >= 0x20 && character <= 0x7e);
    }

    private static BigDecimal decimal(Object value) {
        if (!(value instanceof Number number))
            throw new IllegalArgumentException("Expected a number");
        return new BigDecimal(number.toString());
    }

    private static BigInteger integer(Object value) {
        try {
            return ModelJsonMapper.exactInteger(decimal(value), null, null).toBigIntegerExact();
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Expected an integer", exception);
        }
    }

    private static String asString(Object value) {
        if (!(value instanceof String string))
            throw new IllegalArgumentException("Expected a string");
        return string;
    }

    private static Object nested(Class<?> base, String variant) throws ReflectiveOperationException {
        Class<?> type = Class.forName(base.getName() + "$" + variant);
        Constructor<?> constructor = type.getDeclaredConstructor();
        return constructor.newInstance();
    }

    private Object nested(Class<?> base, String variant, Object value) throws ReflectiveOperationException {
        Class<?> type = Class.forName(base.getName() + "$" + variant);
        Constructor<?> constructor = type.getDeclaredConstructors()[0];
        Class<?> parameterType = constructor.getParameterTypes()[0];
        Object argument = parameterType == URI.class && value instanceof URI ? value
                : convertValue(value, parameterType);
        constructor.setAccessible(true);
        return constructor.newInstance(argument);
    }

}
