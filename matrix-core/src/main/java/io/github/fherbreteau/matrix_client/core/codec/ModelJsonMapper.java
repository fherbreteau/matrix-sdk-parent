package io.github.fherbreteau.matrix_client.core.codec;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.GenericArrayType;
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
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.HashSet;
import java.util.function.BiFunction;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;
import io.github.fherbreteau.matrix_client.model.account.EmailAddress;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
import io.github.fherbreteau.matrix_client.model.e2ee.Key;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyId;
import io.github.fherbreteau.matrix_client.model.e2ee.SignedKey;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.call.CallVersion;
import io.github.fherbreteau.matrix_client.model.push.PushAction;
import io.github.fherbreteau.matrix_client.model.push.PushValue;
import io.github.fherbreteau.matrix_client.model.push.SetPusherRequest;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse;

/** Shared, dependency-free conversion between Matrix model values and neutral JSON-compatible Java values. */
public final class ModelJsonMapper {
    private static final String BASE_URL = "baseUrl";
    private static final String NAMESPACE = "m.";
    private static final String MODEL_PACKAGE = "io.github.fherbreteau.matrix_client.model";
    // Request and response bodies too small to be part of the model
    private static final String CORE_MODEL_PACKAGE = "io.github.fherbreteau.matrix_client.core.internal.model";
    // Components that the specification requires even when null: a null kind deletes the pusher
    private static final Map<Class<?>, Set<String>> REQUIRED_NULLABLE_COMPONENTS = Map.of(SetPusherRequest.class,
            Set.of("kind"));
    // Components of the model that stand for an "m." key without starting with "m"
    private static final Map<Class<?>, Set<String>> UNPREFIXED_NAMESPACED_COMPONENTS = Map.of(
            CapabilitiesResponse.Capabilities.class,
            Set.of("_3pidChanges", "accountModeration", "changePassword", "forgetForcedUponLeave", "getLoginToken",
                    "profileFields", "roomVersions", "setAvatarUrl", "setDisplayname"),
            SyncResponse.RoomSummary.class, Set.of("heroes", "invitedMemberCount", "joinedMemberCount"));
    /** Largest number of integer digits expanded, far above any Matrix value, to bound the cost of exponents. */
    private static final int MAX_INTEGER_DIGITS = 10_000;

    /**
     * Adapter for reading provider-owned JSON tree nodes without adding a JSON dependency to the core module.
     *
     * @param <N>           provider JSON node type
     * @param nullNode      determines whether a node is JSON {@code null}
     * @param objectNode    determines whether a node is a JSON object
     * @param arrayNode     determines whether a node is a JSON array
     * @param textNode      determines whether a node is a JSON string
     * @param booleanNode   determines whether a node is a JSON boolean
     * @param integerNode   determines whether a node is an integral JSON number
     * @param decimalNode   determines whether a node is a decimal JSON number
     * @param textValue     extracts string values
     * @param booleanValue  extracts boolean values
     * @param numberValue   extracts integral numeric values
     * @param decimalValue  extracts decimal numeric values
     * @param objectEntries returns object properties in insertion order
     * @param arrayElements returns array elements in order
     */
    public record JsonTreeAdapter<N>(Predicate<N> nullNode, Predicate<N> objectNode, Predicate<N> arrayNode,
            Predicate<N> textNode, Predicate<N> booleanNode, Predicate<N> integerNode, Predicate<N> decimalNode,
            Function<N, String> textValue, Function<N, Boolean> booleanValue, Function<N, Number> numberValue,
            Function<N, BigDecimal> decimalValue, Function<N, Iterable<Map.Entry<String, N>>> objectEntries,
            Function<N, Iterable<N>> arrayElements) {
    }

    /**
     * Creates an adapter for a provider-specific JSON tree.
     *
     * @param <N>           provider node type
     * @param nullNode      null-node predicate
     * @param objectNode    object-node predicate
     * @param arrayNode     array-node predicate
     * @param textNode      text-node predicate
     * @param booleanNode   boolean-node predicate
     * @param integerNode   integer-node predicate
     * @param decimalNode   decimal-node predicate
     * @param textValue     string extractor
     * @param booleanValue  boolean extractor
     * @param numberValue   integer number extractor
     * @param decimalValue  decimal number extractor
     * @param objectEntries object property extractor
     * @param arrayElements array element extractor
     * @return a configured tree adapter
     */
    public static <N> JsonTreeAdapter<N> jsonTreeAdapter(Predicate<N> nullNode, Predicate<N> objectNode,
            Predicate<N> arrayNode, Predicate<N> textNode, Predicate<N> booleanNode, Predicate<N> integerNode,
            Predicate<N> decimalNode, Function<N, String> textValue, Function<N, Boolean> booleanValue,
            Function<N, Number> numberValue, Function<N, BigDecimal> decimalValue,
            Function<N, Iterable<Map.Entry<String, N>>> objectEntries, Function<N, Iterable<N>> arrayElements) {
        return new JsonTreeAdapter<>(nullNode, objectNode, arrayNode, textNode, booleanNode, integerNode, decimalNode,
                textValue, booleanValue, numberValue, decimalValue, objectEntries, arrayElements);
    }

    /** Marker passed to provider fallback converters for an explicit JSON {@code null} record field. */
    public enum ExplicitNull {
        /** The singleton marker instance. */
        INSTANCE
    }

    /**
     * Returns whether a value is the marker used for an explicitly present JSON {@code null}.
     *
     * @param value the value to inspect
     * @return whether the value is the explicit-null marker
     */
    public static boolean isExplicitNull(Object value) {
        return value == ExplicitNull.INSTANCE;
    }

    private static final String NOTIFY = "notify";
    private static final Set<String> HISTORICAL_PUSH_ACTIONS = Set.of("dont_notify", "coalesce");
    private static final String SET_TWEAK = "set_tweak";
    private static final String TWEAK_VALUE = "value";
    private static final String OTHER = "other";
    private static final String OTHER_PROPERTIES = "otherProperties";

    private static final String KEY = "key";
    private static final String SIGNATURES = "signatures";
    private static final String FALLBACK = "fallback";
    private static final Type SIGNATURES_TYPE = new TypeRef<Map<UserId, Map<KeyId, String>>>() {
    }.type();

    private ModelJsonMapper() {
    }

    /**
     * Converts a supported model value to null, a JSON scalar, an insertion-ordered map, or a list. Record component
     * names are mapped to Matrix wire names and {@code otherProperties}/{@code other} are flattened. An unset component
     * of an SDK record is left out, unless the specification requires it; records defined by applications, maps and
     * lists keep their {@code null} values. {@link PushValue.NullValue} and
     * {@link IdentityServer.BaseUrl.NoIdentityServer} are written as {@code null}, the other push values,
     * {@link CallVersion}s and identity server URLs as the scalar they hold, and a {@link PushAction} as {@code notify}
     * or as a {@code set_tweak} object. An {@link Instant} inside a record is written as milliseconds since the Unix
     * epoch, the unit of Matrix timestamps; outside a record it has no declared unit and is written as an ISO-8601
     * string. Map keys may be strings, identifiers, {@link KeyId}s or enums with a wire value. An unsigned {@link Key}
     * is written as a string and a {@link SignedKey} as an object, and an {@link UnknownEventContent} is written as its
     * raw content.
     *
     * @param value value to convert
     * @return a neutral JSON-compatible value
     * @throws IllegalArgumentException if the value cannot be represented as JSON
     */
    public static Object toJsonValue(Object value) {
        return toJsonValue(value, false);
    }

    private static Object toJsonValue(Object value, boolean inRecord) {
        if (value == null || value instanceof String || value instanceof Boolean || value instanceof Number) {
            return value;
        }
        if (value instanceof Instant instant) {
            return toJsonTimestamp(instant, inRecord);
        }
        if (isStringValue(value)) {
            return value.toString();
        }
        if (value instanceof Duration duration) {
            return duration.toMillis();
        }
        if (value instanceof ProtocolEnumValue enumValue) {
            return enumValue.wireValue();
        }
        if (value instanceof Enum<?>) {
            throw new IllegalArgumentException("Enum declares no wire value: " + value.getClass().getName());
        }
        if (isUnion(value)) {
            return toJsonUnion(value);
        }
        if (value instanceof Key key) {
            return toJsonOneTimeKey(key);
        }
        if (value instanceof UnknownEventContent unknown) {
            return toJsonObject(unknown.content(), inRecord);
        }
        if (value instanceof Map<?, ?> map) {
            return toJsonObject(map, inRecord);
        }
        if (value instanceof Iterable<?> iterable) {
            return toJsonList(iterable, inRecord);
        }
        if (value.getClass().isArray()) {
            return toJsonArray(value, inRecord);
        }
        if (value.getClass().isRecord()) {
            return toJsonRecordValue(value);
        }
        throw new IllegalArgumentException("Unsupported JSON value type: " + value.getClass().getName());
    }

    private static boolean isUnion(Object value) {
        return value instanceof PushValue || value instanceof CallVersion || value instanceof PushAction
                || value instanceof IdentityServer.BaseUrl;
    }

    // Sealed types of the model whose wire form is not an object holding their components
    private static Object toJsonUnion(Object value) {
        return switch (value) {
        case PushValue pushValue -> toJsonScalar(pushValue);
        case CallVersion.StringVersion(var version) -> version;
        case CallVersion.IntegerVersion(var version) -> version;
        case IdentityServer.BaseUrl.Url(var uri) -> uri.toString();
        case IdentityServer.BaseUrl.NoIdentityServer() -> null;
        case PushAction.Notify() -> NOTIFY;
        case PushAction.SetTweak(var tweak, var tweakValue) -> toJsonSetTweak(tweak, tweakValue);
        default -> throw new IllegalArgumentException("Unsupported union type: " + value.getClass().getName());
        };
    }

    private static Object toJsonScalar(PushValue value) {
        return switch (value) {
        case PushValue.StringValue(var text) -> text;
        case PushValue.IntegerValue(var number) -> number;
        case PushValue.BooleanValue(var bool) -> bool;
        case PushValue.NullValue() -> null;
        };
    }

    private static Map<String, Object> toJsonSetTweak(String tweak, PushValue value) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put(SET_TWEAK, tweak);
        if (value != null) {
            result.put(TWEAK_VALUE, toJsonScalar(value));
        }
        return result;
    }

    /**
     * Converts a neutral JSON value to a push action: the string {@code notify}, or an object with a {@code set_tweak}
     * key.
     *
     * @param value the neutral JSON value
     * @return the push action
     * @throws IllegalArgumentException if the value is not a push action of the specification
     * @spec https://spec.matrix.org/v1.19/client-server-api/#actions Push rule actions
     */
    public static PushAction toPushAction(Object value) {
        if (NOTIFY.equals(value)) {
            return new PushAction.Notify();
        }
        if (value instanceof Map<?, ?> action && action.get(SET_TWEAK) instanceof String tweak) {
            return new PushAction.SetTweak(tweak,
                    action.containsKey(TWEAK_VALUE) ? toTweakValue(action.get(TWEAK_VALUE)) : null);
        }
        throw new IllegalArgumentException("Unsupported push action");
    }

    private static PushValue toTweakValue(Object value) {
        if (value == null || isExplicitNull(value))
            return new PushValue.NullValue();
        if (!isPushValueScalar(value))
            throw new IllegalArgumentException("Unsupported push value");
        try {
            return pushValue(value);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Expected an integer", exception);
        }
    }

    /**
     * Returns whether an element of an array must be skipped: the specification requires clients to ignore the
     * {@code dont_notify} and {@code coalesce} push actions.
     *
     * @param elementType the requested type of the elements of the array
     * @param element     the neutral JSON element
     * @return true if the element is a historical push action
     * @spec https://spec.matrix.org/v1.19/client-server-api/#actions Push rule actions
     */
    public static boolean isIgnoredElement(Type elementType, Object element) {
        return elementType == PushAction.class && element instanceof String action
                && HISTORICAL_PUSH_ACTIONS.contains(action);
    }

    private static Object toJsonTimestamp(Instant instant, boolean inRecord) {
        if (inRecord)
            return instant.toEpochMilli();
        return instant.toString();
    }

    private static boolean isStringValue(Object value) {
        return value instanceof URI || isIdentifierRecord(value.getClass());
    }

    private static Map<String, Object> toJsonObject(Map<?, ?> map, boolean inRecord) {
        Map<String, Object> result = new LinkedHashMap<>();
        map.forEach((key, item) -> result.put(toJsonKey(key), toJsonValue(item, inRecord)));
        return result;
    }

    // An explicit list of types: relying on toString() would accept keys that have no wire form
    private static String toJsonKey(Object key) {
        if (key instanceof String text) {
            return text;
        }
        if (key instanceof ProtocolEnumValue enumValue) {
            return enumValue.wireValue();
        }
        if (key != null && isIdentifierRecord(key.getClass())) {
            return key.toString();
        }
        throw new IllegalArgumentException("Unsupported JSON object key");
    }

    private static Object toJsonOneTimeKey(Key key) {
        if (key instanceof SignedKey signed) {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put(KEY, signed.value());
            result.put(SIGNATURES, toJsonValue(signed.signatures(), true));
            if (signed.fallback() != null) {
                result.put(FALLBACK, signed.fallback());
            }
            return result;
        }
        if (key.getClass() == Key.class) {
            return key.value();
        }
        throw new IllegalArgumentException("Unsupported key type: " + key.getClass().getName());
    }

    @SuppressWarnings("unchecked")
    private static SignedKey fromJsonSignedKey(Map<?, ?> source, BiFunction<Object, Type, Object> fallback) {
        Object fallbackFlag = source.get(FALLBACK);
        if (!(source.get(KEY) instanceof String value) || source.get(SIGNATURES) == null
                || fallbackFlag != null && !(fallbackFlag instanceof Boolean)) {
            throw new IllegalArgumentException("Invalid signed key");
        }
        var signatures = (Map<UserId, Map<KeyId, String>>) fromJsonValue(source.get(SIGNATURES), SIGNATURES_TYPE,
                fallback);
        return new SignedKey(value, signatures, (Boolean) fallbackFlag);
    }

    private static List<Object> toJsonList(Iterable<?> iterable, boolean inRecord) {
        List<Object> result = new ArrayList<>();
        iterable.forEach(item -> result.add(toJsonValue(item, inRecord)));
        return result;
    }

    private static List<Object> toJsonArray(Object array, boolean inRecord) {
        int length = Array.getLength(array);
        List<Object> result = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            result.add(toJsonValue(Array.get(array, i), inRecord));
        }
        return result;
    }

    @SuppressWarnings("java:S3011")
    private static Object toJsonRecordValue(Object value) {
        RecordComponent[] components = value.getClass().getRecordComponents();
        if (components.length == 1 && components[0].getType() == String.class && isIdentifierRecord(value.getClass())) {
            try {
                var accessor = components[0].getAccessor();
                if (!accessor.canAccess(value)) {
                    accessor.setAccessible(true);
                }
                return accessor.invoke(value);
            } catch (ReflectiveOperationException e) {
                throw new IllegalArgumentException("Could not read identifier value", e);
            }
        }
        return toJsonRecord(value, components);
    }

    @SuppressWarnings("java:S3011")
    private static Map<String, Object> toJsonRecord(Object value, RecordComponent[] components) {
        Map<String, Object> properties = new LinkedHashMap<>();
        Map<?, ?> extras = Map.of();
        for (RecordComponent component : components) {
            try {
                var accessor = component.getAccessor();
                if (!accessor.canAccess(value)) {
                    accessor.setAccessible(true);
                }
                Object componentValue = accessor.invoke(value);
                if (component.getName().equals(OTHER_PROPERTIES) || component.getName().equals(OTHER)) {
                    if (componentValue != null) {
                        if (!(componentValue instanceof Map<?, ?> map)) {
                            throw new IllegalArgumentException("otherProperties must be a map");
                        }
                        extras = map;
                    }
                } else {
                    String wireName = wireName(value.getClass(), component.getName());
                    if (!isOmitted(value.getClass(), component.getName(), wireName, componentValue)) {
                        properties.put(wireName, toJsonValue(componentValue, true));
                    }
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalArgumentException("Could not read record component", e);
            }
        }
        extras.forEach((key, item) -> {
            if (!(key instanceof String)) {
                throw new IllegalArgumentException("JSON object keys must be strings");
            }
            properties.put((String) key, toJsonValue(item, true));
        });
        return properties;
    }

    /**
     * Converts an ordered JSON object to a record. Provider-specific scalar conversion is delegated to the fallback.
     *
     * @param source     JSON object with wire-name keys
     * @param recordType destination record type
     * @param fallback   conversion for non-record and scalar values
     * @return record instance
     */
    public static Object fromJsonRecord(Map<?, ?> source, Class<?> recordType,
            BiFunction<Object, Type, Object> fallback) {
        return fromJsonRecord(source, recordType, Map.of(), fallback);
    }

    private static Object fromJsonRecord(Map<?, ?> source, Class<?> recordType, Map<TypeVariable<?>, Type> bindings,
            BiFunction<Object, Type, Object> fallback) {
        BiFunction<Object, Type, Object> fieldFallback = timestampFallback(fallback);
        RecordComponent[] components = recordType.getRecordComponents();
        Class<?>[] constructorTypes = new Class<?>[components.length];
        Object[] arguments = new Object[components.length];
        Type[] componentTypes = new Type[components.length];
        Set<String> consumed = declaredWireNames(components);
        List<Integer> extrasIndexes = new ArrayList<>();
        for (int index = 0; index < components.length; index++) {
            RecordComponent component = components[index];
            constructorTypes[index] = component.getType();
            componentTypes[index] = GenericTypes.resolve(component.getGenericType(), bindings);
            if (isExtras(component.getName())) {
                extrasIndexes.add(index);
                continue;
            }
            String wireName = wireName(recordType, component.getName());
            if (recordType == IdentityServer.class && component.getName().equals(BASE_URL))
                wireName = "base_url";
            boolean present = source.containsKey(wireName);
            Object raw = source.get(wireName);
            boolean explicitNullIdentityPreference = recordType == IdentityServer.class
                    && component.getName().equals(BASE_URL) && raw == null && present;
            if (recordType == IdentityServer.class && component.getName().equals(BASE_URL) && !(raw instanceof String)
                    && !explicitNullIdentityPreference) {
                present = false;
                raw = null;
                consumed.remove(wireName);
                consumed.remove(component.getName());
            }
            if (!present && !component.getName().equals(wireName) && !isNamespaced(recordType, wireName)) {
                present = source.containsKey(component.getName());
                raw = source.get(component.getName());
            }
            if (recordType == ServerDiscoveryInformation.class && component.getName().equals("identityServer")
                    && !source.containsKey("m.identity_server")) {
                present = false;
                raw = null;
                consumed.remove(wireName);
                consumed.remove(component.getName());
            }
            if (present) {
                raw = normalizeField(component.getName(), raw);
                boolean explicitNull = (source.containsKey(wireName) && source.get(wireName) == null)
                        || (source.containsKey(component.getName()) && source.get(component.getName()) == null);
                arguments[index] = explicitNull ? fieldFallback.apply(ExplicitNull.INSTANCE, componentTypes[index])
                        : fieldFallback.apply(raw, componentTypes[index]);
                if (!explicitNull && requiresImmutableCopy(componentTypes[index]))
                    arguments[index] = immutableCopy(arguments[index]);
            }
        }
        assignExtras(source, componentTypes, arguments, extrasIndexes, consumed, fieldFallback);
        return invokeConstructor(recordType, constructorTypes, arguments);
    }

    // Matrix timestamps are milliseconds since the Unix epoch. A number has that unit only inside a record, including
    // in the containers of its components.
    private static BiFunction<Object, Type, Object> timestampFallback(BiFunction<Object, Type, Object> fallback) {
        return (value, type) -> {
            if (type == Instant.class && value instanceof Number)
                return Instant.ofEpochMilli(exactInteger(value, Long.MIN_VALUE, Long.MAX_VALUE).longValueExact());
            if (value != null && !isExplicitNull(value) && isContainer(type))
                return fromJsonValue(value, type, timestampFallback(fallback));
            return fallback.apply(value, type);
        };
    }

    private static boolean isContainer(Type type) {
        return type instanceof ParameterizedType || type instanceof GenericArrayType
                || type instanceof Class<?> targetClass && targetClass.isArray();
    }

    /**
     * Converts a neutral JSON value to the requested Java type, delegating provider-specific leaves to the fallback.
     *
     * @param value    the neutral JSON value
     * @param type     the requested Java type
     * @param fallback converter for non-container, non-record types
     * @return the converted value
     */
    public static Object fromJsonValue(Object value, Type type, BiFunction<Object, Type, Object> fallback) {
        if (isExplicitNull(value))
            return fallback.apply(value, type);
        if (value == null) {
            if (type == boolean.class)
                throw new IllegalArgumentException("JSON null is not a valid primitive boolean");
            return null;
        }
        if (type instanceof Class<?> targetClass)
            return fromJsonClass(value, targetClass, fallback);
        if (type instanceof ParameterizedType parameterized)
            return fromJsonParameterized(value, parameterized, fallback);
        if (type instanceof GenericArrayType arrayType && value instanceof List<?> values)
            return fromJsonGenericArray(values, arrayType, fallback);
        throw new IllegalArgumentException("Unsupported target type: " + type.getTypeName());
    }

    private static boolean requiresImmutableCopy(Type type) {
        if (type instanceof ParameterizedType parameterized) {
            Type rawType = parameterized.getRawType();
            return rawType == Map.class || rawType == List.class || rawType == Set.class || rawType == Collection.class
                    || rawType == Iterable.class;
        }
        return type == Object.class || type instanceof Class<?> typeClass && typeClass.isArray();
    }

    private static Object immutableCopy(Object value) {
        if (value == null)
            return null;
        if (value instanceof Map<?, ?> map) {
            Map<Object, Object> copy = new LinkedHashMap<>();
            map.forEach((key, item) -> copy.put(immutableCopy(key), immutableCopy(item)));
            return Collections.unmodifiableMap(copy);
        }
        if (value instanceof List<?> list) {
            List<Object> copy = new ArrayList<>(list.size());
            list.forEach(item -> copy.add(immutableCopy(item)));
            return Collections.unmodifiableList(copy);
        }
        if (value instanceof Set<?> set) {
            Set<Object> copy = new LinkedHashSet<>();
            set.forEach(item -> copy.add(immutableCopy(item)));
            return Collections.unmodifiableSet(copy);
        }
        if (value.getClass().isArray()) {
            List<Object> copy = new ArrayList<>();
            for (int index = 0; index < Array.getLength(value); index++) {
                copy.add(immutableCopy(Array.get(value, index)));
            }
            return Collections.unmodifiableList(copy);
        }
        return value;
    }

    private static Object fromJsonClass(Object value, Class<?> targetClass, BiFunction<Object, Type, Object> fallback) {
        if (targetClass == Object.class)
            return immutableCopy(value);
        if (targetClass == Set.class && value instanceof Iterable<?> iterable) {
            Set<Object> copy = new LinkedHashSet<>();
            iterable.forEach(item -> copy.add(immutableCopy(item)));
            return Collections.unmodifiableSet(copy);
        }
        if (targetClass.isRecord() && isIdentifierRecord(targetClass) && value instanceof String text)
            return constructScalarRecord(targetClass, text);
        if (targetClass == Key.class && value instanceof String text)
            return new Key(text);
        if ((targetClass == Key.class || targetClass == SignedKey.class) && value instanceof Map<?, ?> map)
            return fromJsonSignedKey(map, fallback);
        if (targetClass == PushValue.class && isPushValueScalar(value))
            return pushValue(value);
        if (targetClass == PushAction.class)
            return toPushAction(value);
        if (targetClass.isInstance(value))
            return targetClass == Map.class || targetClass == List.class || targetClass == Set.class
                    ? immutableCopy(value)
                    : value;
        if (targetClass.isRecord() && value instanceof Map<?, ?> map)
            return fromJsonRecord(map, targetClass, fallback);
        if (targetClass.isArray() && value instanceof List<?> list)
            return fromJsonArray(list, targetClass.getComponentType(), fallback);
        return fallback.apply(value, targetClass);
    }

    private static final Set<Class<?>> IDENTIFIER_RECORDS = Set.of(UserId.class, RoomId.class, EventId.class,
            DeviceId.class, RoomAlias.class, RoomIdOrAlias.class, EmailAddress.class, KeyId.class);

    /**
     * Returns whether a record is one of the SDK identifier types whose string form is the wire value.
     *
     * @param targetClass the record class to check
     * @return true for the identified SDK identifier records, false otherwise
     */
    public static boolean isIdentifierRecord(Class<?> targetClass) {
        return IDENTIFIER_RECORDS.contains(targetClass);
    }

    private static boolean isPushValueScalar(Object value) {
        return value instanceof String || value instanceof Boolean || value instanceof Number;
    }

    private static PushValue pushValue(Object value) {
        if (value instanceof String text)
            return new PushValue.StringValue(text);
        if (value instanceof Boolean bool)
            return new PushValue.BooleanValue(bool);
        return new PushValue.IntegerValue(exactInteger(value, Long.MIN_VALUE, Long.MAX_VALUE).longValueExact());
    }

    private static Object fromJsonArray(List<?> values, Class<?> componentType,
            BiFunction<Object, Type, Object> fallback) {
        Object array = Array.newInstance(componentType, values.size());
        for (int index = 0; index < values.size(); index++)
            Array.set(array, index, fromJsonValue(values.get(index), componentType, fallback));
        return array;
    }

    private static Object fromJsonGenericArray(List<?> values, GenericArrayType arrayType,
            BiFunction<Object, Type, Object> fallback) {
        Type componentType = arrayType.getGenericComponentType();
        Object array = Array.newInstance(rawClass(componentType), values.size());
        for (int index = 0; index < values.size(); index++)
            Array.set(array, index, fromJsonValue(values.get(index), componentType, fallback));
        return array;
    }

    private static Class<?> rawClass(Type type) {
        if (type instanceof Class<?> targetClass)
            return targetClass;
        if (type instanceof ParameterizedType parameterized)
            return rawClass(parameterized.getRawType());
        if (type instanceof GenericArrayType arrayType)
            return rawClass(arrayType.getGenericComponentType()).arrayType();
        throw new IllegalArgumentException("Unsupported array component type: " + type.getTypeName());
    }

    private static Object fromJsonParameterized(Object value, ParameterizedType parameterized,
            BiFunction<Object, Type, Object> fallback) {
        Type raw = parameterized.getRawType();
        Type[] arguments = parameterized.getActualTypeArguments();
        if (raw == List.class || raw == Collection.class || raw == Iterable.class)
            return fromJsonList(value, arguments[0], fallback);
        if (raw == Set.class)
            return fromJsonSet(value, arguments[0], fallback);
        if (raw == Map.class)
            return fromJsonMap(value, arguments, fallback);
        if (raw instanceof Class<?> rawClass && rawClass.isRecord())
            return fromJsonRecord(asMap(value), rawClass, GenericTypes.bindings(rawClass, parameterized),
                    (field, fieldType) -> fromJsonRecordField(field, fieldType, fallback));
        throw new IllegalArgumentException("Unsupported parameterized target type: " + parameterized.getTypeName());
    }

    private static Map<?, ?> asMap(Object value) {
        if (value instanceof Map<?, ?> map)
            return map;
        throw new IllegalArgumentException("Expected a JSON object");
    }

    private static List<Object> fromJsonList(Object value, Type elementType,
            BiFunction<Object, Type, Object> fallback) {
        if (!(value instanceof List<?> values))
            throw new IllegalArgumentException("Expected a JSON array");
        List<Object> result = new ArrayList<>(values.size());
        for (Object item : values) {
            if (!isIgnoredElement(elementType, item))
                result.add(fromJsonValue(item, elementType, fallback));
        }
        return Collections.unmodifiableList(result);
    }

    private static Set<Object> fromJsonSet(Object value, Type elementType, BiFunction<Object, Type, Object> fallback) {
        if (!(value instanceof Iterable<?> values))
            throw new IllegalArgumentException("Expected a JSON array");
        Set<Object> result = new LinkedHashSet<>();
        values.forEach(item -> result.add(fromJsonValue(item, elementType, fallback)));
        return Collections.unmodifiableSet(result);
    }

    private static Map<Object, Object> fromJsonMap(Object value, Type[] arguments,
            BiFunction<Object, Type, Object> fallback) {
        if (!(value instanceof Map<?, ?> values))
            throw new IllegalArgumentException("Expected a JSON object");
        Map<Object, Object> converted = new LinkedHashMap<>();
        values.forEach((key, item) -> converted.put(fromJsonValue(key, arguments[0], fallback),
                fromJsonValue(item, arguments[1], fallback)));
        return Collections.unmodifiableMap(converted);
    }

    @SuppressWarnings("java:S3011")
    private static Object constructScalarRecord(Class<?> targetClass, String text) {
        // The only identifier made of two parts, so without a constructor taking its string form
        if (targetClass == KeyId.class)
            return KeyId.of(text);
        try {
            Constructor<?> constructor = targetClass.getDeclaredConstructor(String.class);
            if (!constructor.canAccess(null))
                constructor.setAccessible(true);
            return constructor.newInstance(text);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException("Could not construct scalar model value", exception);
        }
    }

    /**
     * Converts a neutral JSON scalar to the requested Java type when the conversion is provider-independent.
     * 
     * @param value    the neutral JSON scalar
     * @param type     the requested Java type
     * @param fallback converter for provider-specific scalar values
     * @return the converted value
     * @throws IllegalArgumentException if the value cannot be converted to the requested type
     */
    public static Object convertScalar(Object value, Type type, BiFunction<Object, Type, Object> fallback) {
        if (!(type instanceof Class<?> targetClass))
            return fallback.apply(value, type);
        if (targetClass == String.class && value instanceof String)
            return value;
        if (targetClass == boolean.class || targetClass == Boolean.class) {
            if (value instanceof Boolean)
                return value;
            if (value == null && targetClass == Boolean.class)
                return null;
            throw new IllegalArgumentException("Expected a boolean");
        }
        if (isIntegerType(targetClass))
            return convertInteger(value, targetClass);
        if (targetClass == BigDecimal.class && value instanceof Number number)
            return number instanceof BigDecimal ? number : new BigDecimal(number.toString());
        if (targetClass == BigInteger.class)
            return exactInteger(value, null, null).toBigIntegerExact();
        return fallback.apply(value, type);
    }

    /**
     * Returns whether a class is an integer type (primitive or boxed).
     * 
     * @param targetClass the class to check
     * @return true if the class is an integer type, false otherwise
     */
    public static boolean isIntegerType(Class<?> targetClass) {
        return targetClass == int.class || targetClass == Integer.class || targetClass == long.class
                || targetClass == Long.class || targetClass == byte.class || targetClass == Byte.class
                || targetClass == short.class || targetClass == Short.class;
    }

    private static Object convertInteger(Object value, Class<?> targetClass) {
        if (targetClass == int.class || targetClass == Integer.class)
            return exactInteger(value, Integer.MIN_VALUE, Integer.MAX_VALUE).intValueExact();
        if (targetClass == long.class || targetClass == Long.class)
            return exactInteger(value, Long.MIN_VALUE, Long.MAX_VALUE).longValueExact();
        if (targetClass == byte.class || targetClass == Byte.class)
            return exactInteger(value, Byte.MIN_VALUE, Byte.MAX_VALUE).byteValueExact();
        return exactInteger(value, Short.MIN_VALUE, Short.MAX_VALUE).shortValueExact();
    }

    /**
     * Parses a duration represented as a millisecond count or as an ISO-8601 duration.
     *
     * @param value the millisecond count or ISO-8601 duration
     * @return the parsed duration
     */
    public static Duration parseDuration(String value) {
        try {
            return Duration.ofMillis(Long.parseLong(value));
        } catch (NumberFormatException ignored) {
            return Duration.parse(value);
        }
    }

    /**
     * Converts a neutral JSON number to a BigDecimal representing an exact integer, optionally checking bounds.
     *
     * @param value   the neutral JSON number
     * @param minimum the minimum allowed value
     * @param maximum the maximum allowed value
     * @return the converted BigDecimal
     */
    public static BigDecimal exactInteger(Object value, Number minimum, Number maximum) {
        Number number = (Number) Objects.requireNonNull(value);
        BigDecimal decimal = number instanceof BigDecimal bigDecimal ? bigDecimal : new BigDecimal(number.toString());
        if (decimal.signum() == 0)
            return checkRange(BigInteger.ZERO, minimum, maximum);
        // Checked before expanding the number: 1e50000000 would otherwise materialize millions of digits
        long integerDigits = (long) decimal.precision() - decimal.scale();
        if (integerDigits <= 0)
            throw new ArithmeticException("Expected an integer");
        if (integerDigits > MAX_INTEGER_DIGITS)
            throw new IllegalArgumentException("Integer is out of range");
        return checkRange(decimal.toBigIntegerExact(), minimum, maximum);
    }

    private static BigDecimal checkRange(BigInteger integer, Number minimum, Number maximum) {
        if (minimum != null && integer.compareTo(BigInteger.valueOf(minimum.longValue())) < 0
                || maximum != null && integer.compareTo(BigInteger.valueOf(maximum.longValue())) > 0)
            throw new IllegalArgumentException("Integer is out of range");
        return new BigDecimal(integer);
    }

    /** Materializes a provider JSON tree in insertion order using only neutral JDK JSON value types. */
    /**
     * Converts a provider JSON tree to ordered neutral Java values.
     *
     * @param <N>     provider JSON node type
     * @param node    provider JSON tree node
     * @param adapter provider tree accessor
     * @return null, scalar, ordered map, or list representing the JSON value
     */
    public static <N> Object toNeutralJsonValue(N node, JsonTreeAdapter<N> adapter) {
        if (adapter.nullNode().test(node))
            return null;
        if (adapter.objectNode().test(node)) {
            Map<String, Object> result = new LinkedHashMap<>();
            for (Map.Entry<String, N> entry : adapter.objectEntries().apply(node))
                result.put(entry.getKey(), toNeutralJsonValue(entry.getValue(), adapter));
            return immutableCopy(result);
        }
        if (adapter.arrayNode().test(node)) {
            List<Object> result = new ArrayList<>();
            for (N item : adapter.arrayElements().apply(node))
                result.add(toNeutralJsonValue(item, adapter));
            return immutableCopy(result);
        }
        if (adapter.textNode().test(node))
            return adapter.textValue().apply(node);
        if (adapter.booleanNode().test(node))
            return adapter.booleanValue().apply(node);
        if (adapter.integerNode().test(node))
            return adapter.numberValue().apply(node);
        if (adapter.decimalNode().test(node))
            return adapter.decimalValue().apply(node);
        return null;
    }

    /**
     * Converts a raw JSON value to a record field value.
     *
     * @param raw      the raw JSON value
     * @param type     the type of the record field
     * @param fallback the fallback function to use if conversion fails
     * @return the converted record field value
     */
    public static Object fromJsonRecordField(Object raw, Type type, BiFunction<Object, Type, Object> fallback) {
        if (isExplicitNull(raw)) {
            if (type == IdentityServer.BaseUrl.class)
                return new IdentityServer.BaseUrl.NoIdentityServer();
            if (type == PushValue.class)
                return new PushValue.NullValue();
            return null;
        }
        if (raw == null && type == IdentityServer.BaseUrl.class)
            return null;
        if (raw == null && type instanceof ParameterizedType parameterized) {
            if (parameterized.getRawType() == List.class && parameterized.getActualTypeArguments()[0] == String.class)
                return List.of();
            if (parameterized.getRawType() == Map.class)
                return Map.of();
        }
        Object converted = fromJsonValue(raw, type, fallback);
        if (type instanceof Class<?> targetClass && targetClass.isRecord()) {
            return converted;
        }
        return converted == null ? null : immutableCopy(converted);
    }

    private static Object normalizeField(String name, Object value) {
        if (name.equals("via") && value == null)
            return List.of();
        if (name.equals("candidate") && value == null)
            return "";
        if (name.equals("order") && value instanceof Number)
            return null;
        if (name.equals("order") && value instanceof String order && !isValidSpaceOrder(order))
            return null;
        if (name.equals("alias") && value instanceof String alias && alias.isEmpty())
            return null;
        if (name.equals("allowIpLiterals") && value != null && !(value instanceof Boolean))
            return Boolean.TRUE;
        return value;
    }

    private static void assignExtras(Map<?, ?> source, Type[] componentTypes, Object[] arguments,
            List<Integer> extraIndexes, Set<String> consumed, BiFunction<Object, Type, Object> fallback) {
        if (extraIndexes.isEmpty())
            return;
        Map<String, Object> extras = new LinkedHashMap<>();
        source.forEach((key, item) -> {
            if (key instanceof String text && !consumed.contains(text))
                extras.put(text, item);
        });
        for (Integer index : extraIndexes) {
            Type generic = componentTypes[index];
            if (generic instanceof ParameterizedType parameterized
                    && parameterized.getActualTypeArguments()[1] != Object.class) {
                Map<String, Object> typedExtras = new LinkedHashMap<>();
                for (Map.Entry<String, Object> entry : extras.entrySet())
                    typedExtras.put(entry.getKey(),
                            toTypedValue(entry.getValue(), parameterized.getActualTypeArguments()[1], fallback));
                extras.putAll(typedExtras);
            }
            arguments[index] = immutableCopy(extras);
        }
    }

    @SuppressWarnings("java:S3011")
    private static Object invokeConstructor(Class<?> recordType, Class<?>[] parameterTypes, Object[] arguments) {
        try {
            Constructor<?> constructor = recordType.getDeclaredConstructor(parameterTypes);
            if (!constructor.canAccess(null))
                constructor.setAccessible(true);
            return constructor.newInstance(arguments);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalArgumentException("Could not construct model record", exception);
        }
    }

    private static Object toTypedValue(Object value, Type type, BiFunction<Object, Type, Object> fallback) {
        if (value == null)
            return null;
        if (type instanceof ParameterizedType parameterized && parameterized.getRawType() == List.class
                && value instanceof List<?> list) {
            return list.stream().map(item -> toTypedValue(item, parameterized.getActualTypeArguments()[0], fallback))
                    .toList();
        }
        return fallback.apply(value, type);
    }

    private static boolean isExtras(String name) {
        return name.equals(OTHER_PROPERTIES) || name.equals(OTHER);
    }

    /**
     * Returns every wire name declared by the record components, including absent optional properties, so that
     * extra-property capture never re-captures a declared field.
     *
     * @param components the record components
     * @return the set of declared wire names and Java component names, without the Java names of the namespaced
     *         components of the SDK model
     */
    public static Set<String> declaredWireNames(RecordComponent[] components) {
        Set<String> names = new HashSet<>();
        for (RecordComponent component : components) {
            Class<?> recordType = component.getDeclaringRecord();
            String wireName = wireName(recordType, component.getName());
            names.add(wireName);
            if (!isNamespaced(recordType, wireName)) {
                names.add(component.getName());
            }
        }
        return names;
    }

    private static boolean isValidSpaceOrder(String order) {
        return order.length() <= 50 && order.chars().allMatch(character -> character >= 0x20 && character <= 0x7e);
    }

    /**
     * Returns the Matrix JSON wire name of a record component.
     * <p>
     * In a record of the SDK model, a component named {@code m} followed by an upper case letter stands for a key of
     * the {@code m.} namespace ({@code mRelatesTo} is {@code m.relates_to}), as do the components of the server
     * capabilities and of the room summary. Other records, such as the ones an application defines, follow
     * {@link #explicitWireName(String)} then {@link #toWireName(String)}.
     *
     * @param recordType    the record declaring the component
     * @param componentName the Java component name
     * @return the corresponding Matrix JSON wire name
     */
    public static String wireName(Class<?> recordType, String componentName) {
        String explicitName = explicitWireName(componentName);
        if (explicitName != null) {
            return explicitName;
        }
        if (isModelRecord(recordType)) {
            if (UNPREFIXED_NAMESPACED_COMPONENTS.getOrDefault(recordType, Set.of()).contains(componentName)) {
                String name = toWireName(componentName);
                return NAMESPACE + (name.startsWith("_") ? name.substring(1) : name);
            }
            if (componentName.length() > 1 && componentName.charAt(0) == 'm'
                    && Character.isUpperCase(componentName.charAt(1))) {
                return NAMESPACE
                        + toWireName(Character.toLowerCase(componentName.charAt(1)) + componentName.substring(2));
            }
        }
        return toWireName(componentName);
    }

    private static boolean isModelRecord(Class<?> recordType) {
        return recordType.getPackageName().equals(MODEL_PACKAGE)
                || recordType.getPackageName().startsWith(MODEL_PACKAGE + ".");
    }

    private static boolean isNamespaced(Class<?> recordType, String wireName) {
        return isModelRecord(recordType) && wireName.startsWith(NAMESPACE);
    }

    private static boolean isOmitted(Class<?> recordType, String name, String wireName, Object value) {
        if (value == null) {
            return isSdkRecord(recordType)
                    && !REQUIRED_NULLABLE_COMPONENTS.getOrDefault(recordType, Set.of()).contains(name);
        }
        // The message records turn an absent m.new_content into an empty map
        return isNamespaced(recordType, wireName) && wireName.equals("m.new_content") && value instanceof Map<?, ?> map
                && map.isEmpty();
    }

    private static boolean isSdkRecord(Class<?> recordType) {
        return isModelRecord(recordType) || recordType.getPackageName().equals(CORE_MODEL_PACKAGE);
    }

    /**
     * Converts a Java component name to its Matrix JSON wire name.
     *
     * @param name the Java component name
     * @return the corresponding Matrix JSON wire name
     */
    public static String toWireName(String name) {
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

    /**
     * Returns a special Matrix wire name, or {@code null} when ordinary name conversion applies.
     *
     * @param componentName the Java component name
     * @return the corresponding Matrix JSON wire name or {@code null}
     */
    public static String explicitWireName(String componentName) {
        return switch (componentName) {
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
}
