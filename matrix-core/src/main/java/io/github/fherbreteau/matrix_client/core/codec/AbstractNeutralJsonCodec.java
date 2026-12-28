package io.github.fherbreteau.matrix_client.core.codec;

import java.lang.reflect.Array;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;
import io.github.fherbreteau.matrix_client.model.e2ee.Key;
import io.github.fherbreteau.matrix_client.model.e2ee.SignedKey;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.call.CallVersion;
import io.github.fherbreteau.matrix_client.model.push.PushAction;
import io.github.fherbreteau.matrix_client.model.push.PushValue;

/**
 * Base class of the codecs that parse a whole document into neutral JSON values before binding it to Java types.
 *
 * <p>
 * Neutral values are {@code null}, {@link String}, {@link Boolean}, {@link Number} ({@link BigInteger} or
 * {@link BigDecimal}), ordered {@link Map}s and {@link List}s, as returned by
 * {@link ModelJsonMapper#toNeutralJsonValue}. Implementations only provide the parsing. Instances are safe to share
 * between threads if the implementation of {@link #parse} and {@link #convertUnsupported} is. It has no Matrix
 * specification counterpart.
 */
public abstract class AbstractNeutralJsonCodec implements JsonCodec {

    /** Creates the base codec. */
    protected AbstractNeutralJsonCodec() {
    }

    /**
     * Parses a JSON document.
     *
     * @param json the JSON document
     * @return the neutral value of the document
     * @throws RuntimeException if the document is not valid JSON
     */
    protected abstract Object parse(String json);

    /**
     * Converts a value to a class that has no shared conversion rule. The default implementation rejects the class.
     *
     * @param value the neutral value, never {@code null}
     * @param type  the requested class
     * @return the converted value
     * @throws IllegalArgumentException if the class is not supported
     */
    protected Object convertUnsupported(Object value, Class<?> type) {
        throw new IllegalArgumentException("Unsupported target type: " + type.getTypeName());
    }

    @Override
    public <T> T deserialize(String json, Class<T> type) {
        Objects.requireNonNull(type, "type");
        return deserialize(json, TypeRef.of(type));
    }

    @Override
    public <T> T deserialize(byte[] json, Class<T> type) {
        Objects.requireNonNull(type, "type");
        return deserialize(json, TypeRef.of(type));
    }

    @Override
    public <T> T deserialize(byte[] json, TypeRef<T> type) {
        Objects.requireNonNull(json, "json");
        return deserialize(new String(json, StandardCharsets.UTF_8), type);
    }

    @Override
    public <T> T deserialize(String json, TypeRef<T> type) {
        Objects.requireNonNull(json, "json");
        Objects.requireNonNull(type, "type");
        try {
            @SuppressWarnings("unchecked")
            T value = (T) convert(parse(json), type.type());
            return value;
        } catch (RuntimeException exception) {
            throw CodecMatrixException.deserializationException("Could not deserialize JSON value", exception);
        }
    }

    @Override
    public <T> String serialize(T value) {
        return serialize(value, JsonSerializationMode.REQUEST);
    }

    @Override
    public <T> String serialize(T value, JsonSerializationMode mode) {
        Objects.requireNonNull(mode, "mode");
        try {
            return CanonicalJsonWriter.write(ModelJsonMapper.toJsonValue(value), mode);
        } catch (CodecMatrixException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw CodecMatrixException.serializationException("Could not serialize JSON value", exception);
        }
    }

    @Override
    public <T> byte[] serializeToBytes(T value) {
        return serializeToBytes(value, JsonSerializationMode.REQUEST);
    }

    @Override
    public <T> byte[] serializeToBytes(T value, JsonSerializationMode mode) {
        return serialize(value, mode).getBytes(StandardCharsets.UTF_8);
    }

    private Object convert(Object value, Type type) {
        if (value == null || ModelJsonMapper.isExplicitNull(value))
            return convertNull(type);
        if (type instanceof Class<?> targetClass)
            return convertClass(value, targetClass);
        return ModelJsonMapper.fromJsonValue(value, type, this::convert);
    }

    private static Object convertNull(Type type) {
        if (type == PushValue.class)
            return new PushValue.NullValue();
        if (type == IdentityServer.BaseUrl.class)
            return new IdentityServer.BaseUrl.NoIdentityServer();
        if (type == boolean.class)
            throw new IllegalArgumentException("JSON null is not a valid primitive boolean");
        return null;
    }

    private Object convertClass(Object value, Class<?> type) {
        if (type == Object.class)
            return value;
        if (type == String.class)
            return string(value);
        if (type == boolean.class || type == Boolean.class || type == BigInteger.class
                || ModelJsonMapper.isIntegerType(type))
            return ModelJsonMapper.convertScalar(value, type, this::convert);
        if (type == BigDecimal.class)
            return decimal(value);
        if (type == float.class || type == Float.class)
            return decimal(value).floatValue();
        if (type == double.class || type == Double.class)
            return decimal(value).doubleValue();
        if (type == URI.class)
            return URI.create(string(value));
        if (type == Instant.class)
            // A standalone number has no declared unit, unlike an Instant record component
            return Instant.parse(string(value));
        if (type == Duration.class)
            return value instanceof Number ? Duration.ofMillis(longValue(value))
                    : ModelJsonMapper.parseDuration(string(value));
        if (type.isEnum())
            return convertEnum(value, type);
        return convertStructured(value, type);
    }

    private Object convertStructured(Object value, Class<?> type) {
        // Only the shapes the shared mapper converts itself: any other would come back here
        if (isKeyValue(value, type))
            return ModelJsonMapper.fromJsonValue(value, type, this::convert);
        if (type == CallVersion.class)
            return value instanceof Number ? new CallVersion.IntegerVersion(longValue(value))
                    : new CallVersion.StringVersion(string(value));
        if (type == PushValue.class)
            return convertPushValue(value);
        if (type == PushAction.class)
            return ModelJsonMapper.toPushAction(value);
        if (type == IdentityServer.BaseUrl.class)
            return new IdentityServer.BaseUrl.Url(URI.create(string(value)));
        if (type.isRecord() && value instanceof String)
            return ModelJsonMapper.isIdentifierRecord(type) ? ModelJsonMapper.fromJsonValue(value, type, this::convert)
                    : convertUnsupported(value, type);
        if (type.isArray() && value instanceof List<?> list)
            return convertArray(list, type.getComponentType());
        if (Map.class.isAssignableFrom(type) || Collection.class.isAssignableFrom(type) || type == Iterable.class)
            return convertContainer(value, type);
        if (value instanceof Map<?, ?> map) {
            if (type.isRecord())
                return convertRecord(map, type);
            if (type.isSealed() && type.getPermittedSubclasses().length == 1)
                return convertRecord(map, type.getPermittedSubclasses()[0]);
        }
        return convertUnsupported(value, type);
    }

    private static boolean isKeyValue(Object value, Class<?> type) {
        if (value instanceof String)
            return type == Key.class;
        return value instanceof Map<?, ?> && (type == Key.class || type == SignedKey.class);
    }

    // Only the collection interfaces can be honored: the parsed containers are immutable JDK implementations
    private Object convertContainer(Object value, Class<?> type) {
        if (type == Map.class && value instanceof Map<?, ?>)
            return value;
        if ((type == List.class || type == Collection.class || type == Iterable.class) && value instanceof List<?>)
            return value;
        if (type == Set.class && value instanceof List<?>)
            return ModelJsonMapper.fromJsonValue(value, type, this::convert);
        throw new IllegalArgumentException("Unsupported target type: " + type.getTypeName());
    }

    private static String string(Object value) {
        if (value instanceof String text)
            return text;
        throw new IllegalArgumentException("Expected a string");
    }

    private static BigDecimal decimal(Object value) {
        if (value instanceof BigDecimal decimal)
            return decimal;
        if (value instanceof Number number)
            return new BigDecimal(number.toString());
        throw new IllegalArgumentException("Expected a number");
    }

    private static long longValue(Object value) {
        return ModelJsonMapper.exactInteger(value, Long.MIN_VALUE, Long.MAX_VALUE).longValueExact();
    }

    private static Object convertEnum(Object value, Class<?> type) {
        if (!(value instanceof String text))
            throw new IllegalArgumentException("Expected an enum identifier string");
        for (Object constant : type.getEnumConstants()) {
            if (constant instanceof ProtocolEnumValue protocolEnum && protocolEnum.wireValue().equals(text))
                return constant;
        }
        throw new IllegalArgumentException("Unknown enum value");
    }

    private static PushValue convertPushValue(Object value) {
        return switch (value) {
        case String text -> new PushValue.StringValue(text);
        case Boolean bool -> new PushValue.BooleanValue(bool);
        case Number number -> new PushValue.IntegerValue(longValue(number));
        default -> throw new IllegalArgumentException("Unsupported push value");
        };
    }

    private Object convertArray(List<?> values, Class<?> componentType) {
        Object result = Array.newInstance(componentType, values.size());
        for (int index = 0; index < values.size(); index++)
            Array.set(result, index, convert(values.get(index), componentType));
        return result;
    }

    private Object convertRecord(Map<?, ?> source, Class<?> type) {
        return ModelJsonMapper.fromJsonRecord(source, type,
                (raw, fieldType) -> ModelJsonMapper.fromJsonRecordField(raw, fieldType, this::convert));
    }
}
