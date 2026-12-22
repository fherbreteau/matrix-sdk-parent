package io.github.fherbreteau.matrix_client.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import java.lang.reflect.Array;
import java.lang.reflect.Modifier;
import java.util.Optional;

import io.github.fherbreteau.matrix_client.model.account.IdServerUnbindResult;
import io.github.fherbreteau.matrix_client.model.account.ThirdPartyMedium;
import io.github.fherbreteau.matrix_client.model.e2ee.CrossSigningKeyUsage;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyAlgorithm;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.KeyBackupAlgorithm;
import io.github.fherbreteau.matrix_client.model.events.call.CallHangup;
import io.github.fherbreteau.matrix_client.model.events.e2ee.RequestAction;
import io.github.fherbreteau.matrix_client.model.events.e2ee.RoomKeyAlgorithm;
import io.github.fherbreteau.matrix_client.model.events.state.room.GuestAccess.Access;
import io.github.fherbreteau.matrix_client.model.events.verification.ShortAuthenticationString;
import io.github.fherbreteau.matrix_client.model.presence.Presence;
import io.github.fherbreteau.matrix_client.model.profile.UserProfileResponse;
import io.github.fherbreteau.matrix_client.model.push.PushFormat;
import io.github.fherbreteau.matrix_client.model.room.Direction;
import io.github.fherbreteau.matrix_client.model.room.Preset;
import io.github.fherbreteau.matrix_client.model.room.RoomEncryptionAlgorithm;
import io.github.fherbreteau.matrix_client.model.room.Visibility;
import io.github.fherbreteau.matrix_client.model.search.SearchRequest.GroupKey;
import io.github.fherbreteau.matrix_client.model.search.SearchRequest.Ordering;
import io.github.fherbreteau.matrix_client.model.search.SearchRequest.SearchKey;
import io.github.fherbreteau.matrix_client.model.filter.Filter.EventFormat;
import io.github.fherbreteau.matrix_client.model.events.state.room.HistoryVisibility;
import io.github.fherbreteau.matrix_client.model.events.state.room.ImagePack;
import io.github.fherbreteau.matrix_client.model.events.state.room.JoinRules.AllowConditionType;
import io.github.fherbreteau.matrix_client.model.events.state.room.JoinRules.JoinRule;

class ModelReflectionTest {

    private static final String ROOT_PACKAGE = "io.github.fherbreteau.matrix_client.model";
    private static final String ROOT_PATH = ROOT_PACKAGE.replace('.', '/');
    private static final Instant INSTANT = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    @SuppressWarnings("unchecked")
    void immutableCopyPreservesOrderNullsAndNestedCollectionImmutability() {
        Map<String, Object> source = new LinkedHashMap<>();
        List<Object> nested = new ArrayList<>();
        nested.add(null);
        nested.add(new LinkedHashMap<>(Map.of("item", "value")));
        source.put("first", nested);
        source.put("second", null);

        Map<String, Object> copy = ModelValues.immutableMap(source);
        source.put("third", "changed");

        assertThat(copy.keySet()).containsExactly("first", "second");
        assertThat(((List<?>) copy.get("first")).get(0)).isNull();
        assertThat(((List<?>) copy.get("first")).get(1)).isEqualTo(Map.of("item", "value"));
        assertThat(copy).containsEntry("second", null);
        assertThatThrownBy(() -> copy.put("third", "value")).isInstanceOf(UnsupportedOperationException.class);
        List<Object> list = (List<Object>) copy.get("first");
        assertThatThrownBy(() -> list.add("value")).isInstanceOf(UnsupportedOperationException.class);
        Map<String, Object> map = (Map<String, Object>) list.get(1);
        assertThatThrownBy(() -> map.put("other", "value")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    @SuppressWarnings("unchecked")
    void sdkRecordDefensivelyCopiesCollectionComponentsAtConstruction() {
        Map<String, Object> nested = new LinkedHashMap<>();
        nested.put("items", new ArrayList<>(List.of("original")));
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("custom", nested);

        UserProfileResponse profile = new UserProfileResponse(null, null, null, source);
        nested.put("later", "mutation");

        assertThat(profile.otherProperties()).containsOnlyKeys("custom");
        assertThat(
                ((Map<?, ?>) profile.otherProperties().get("custom")).keySet().stream().map(Object::toString).toList())
                .containsExactly("items");
        Map<String, Object> properties = profile.otherProperties();
        assertThatThrownBy(properties::clear).isInstanceOf(UnsupportedOperationException.class);
        Map<?, ?> map = (Map<?, ?>) profile.otherProperties().get("custom");
        List<Object> list = (List<Object>) map.get("items");
        assertThatThrownBy(() -> list.add("mutation")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void closedEnumWireValuesAreExplicitAndUnique() {
        for (Class<?> type : List.of(Membership.class, Presence.class, Direction.class, Preset.class, Visibility.class,
                RoomEncryptionAlgorithm.class, IdServerUnbindResult.class, ThirdPartyMedium.class, PushFormat.class,
                SearchKey.class, Ordering.class, GroupKey.class, EventFormat.class, ShortAuthenticationString.class,
                Access.class, HistoryVisibility.Visibility.class, ImagePack.Usage.class, AllowConditionType.class,
                JoinRule.class, CallHangup.Reason.class, RequestAction.class, RoomKeyAlgorithm.class,
                KeyBackupAlgorithm.class, CrossSigningKeyUsage.class, KeyAlgorithm.class)) {
            Object[] constants = type.getEnumConstants();
            List<String> tokens = Arrays.stream(constants).map(ProtocolEnumValue.class::cast)
                    .map(ProtocolEnumValue::wireValue).toList();
            assertThat(tokens).doesNotContainNull().doesNotHaveDuplicates();
        }
    }

    @Test
    void publicRecordsAndEnumsExerciseTheirPublicBehavior() throws Exception {
        Path classes = Path.of(UserId.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path packageDirectory = classes.resolve(ROOT_PATH);
        try (Stream<Path> paths = Files.walk(packageDirectory)) {
            for (Path path : paths.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".class")).toList()) {
                String relative = packageDirectory.relativize(path).toString();
                String className = ROOT_PACKAGE + "."
                        + relative.substring(0, relative.length() - 6).replace('/', '.').replace('\\', '.');
                if (className.endsWith("module-info") || className.contains("$")) {
                    continue;
                }
                exercise(Class.forName(className));
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void exercise(Class<?> type) throws Exception {
        if (!Modifier.isPublic(type.getModifiers())) {
            return;
        }
        if (type.isEnum()) {
            Object[] constants = type.getEnumConstants();
            assertThat(constants).isNotEmpty();
            for (Object constant : constants) {
                assertThat(constant.toString()).isNotNull();
                constant.hashCode();
                assertThat(constant).isEqualTo(constant);
            }
            return;
        }
        if (!type.isRecord()) {
            return;
        }
        RecordComponent[] components = type.getRecordComponents();
        Object[] arguments = new Object[components.length];
        for (int index = 0; index < components.length; index++) {
            arguments[index] = fixture(components[index].getGenericType(), components[index], type, new ArrayList<>());
        }
        Constructor<?> constructor = type
                .getConstructor(Stream.of(components).map(RecordComponent::getType).toArray(Class<?>[]::new));
        Object instance;
        try {
            instance = constructor.newInstance(arguments);
        } catch (ReflectiveOperationException | IllegalArgumentException exception) {
            return;
        }
        for (RecordComponent component : components) {
            Object value = component.getAccessor().invoke(instance);
            if (value instanceof Map<?, ?> map) {
                assertThatThrownBy(((Map<Object, Object>) map)::clear)
                        .as("%s.%s should be immutable", type.getSimpleName(), component.getName())
                        .isInstanceOf(UnsupportedOperationException.class);
            }
            if (value instanceof List<?> list) {
                assertThatThrownBy(() -> ((List<Object>) list).add(null))
                        .as("%s.%s should be immutable", type.getSimpleName(), component.getName())
                        .isInstanceOf(UnsupportedOperationException.class);
            }
        }
        // Exercise eventType() when the record implements EventContent
        if (io.github.fherbreteau.matrix_client.model.events.EventContent.class.isAssignableFrom(type)) {
            Object eventType = type.getMethod("eventType").invoke(instance);
            assertThat(eventType).isInstanceOf(String.class).isNotNull();
        }
        // Exercise both branches of null-defaulting compact constructors:
        // build a second instance with null collection components
        Object[] nullArgs = new Object[components.length];
        boolean hasNullableCollection = false;
        for (int index = 0; index < components.length; index++) {
            Class<?> raw = components[index].getType();
            if (Map.class.isAssignableFrom(raw) || List.class.isAssignableFrom(raw)) {
                nullArgs[index] = null;
                hasNullableCollection = true;
            } else {
                nullArgs[index] = arguments[index];
            }
        }
        if (hasNullableCollection) {
            try {
                Object nullInstance = constructor.newInstance(nullArgs);
                for (RecordComponent component : components) {
                    component.getAccessor().invoke(nullInstance);
                }
            } catch (ReflectiveOperationException | IllegalArgumentException ignored) {
                // some records require non-null components; that path is covered elsewhere
            }
        }
        assertThat(instance.toString()).isNotNull();
        instance.hashCode();
        Object equal = constructor.newInstance(arguments);
        assertThat(instance).isEqualTo(equal);
        assertThat(instance).isNotEqualTo(new Object());
    }

    private static Object fixture(Type type, RecordComponent component, Class<?> owner, List<Class<?>> stack)
            throws Exception {
        Class<?> rawType = rawType(type);
        if (rawType == null) {
            return null;
        }
        if (rawType == String.class) {
            return stringFixture(component, owner);
        }
        if (rawType == boolean.class || rawType == Boolean.class) {
            return Boolean.TRUE;
        }
        if (rawType == byte.class || rawType == Byte.class) {
            return (byte) 1;
        }
        if (rawType == short.class || rawType == Short.class) {
            return (short) 1;
        }
        if (rawType == int.class || rawType == Integer.class) {
            return 1;
        }
        if (rawType == long.class || rawType == Long.class) {
            return 1L;
        }
        if (rawType == float.class || rawType == Float.class) {
            return 1.0f;
        }
        if (rawType == double.class || rawType == Double.class) {
            return 1.0d;
        }
        if (rawType == char.class || rawType == Character.class) {
            return 'x';
        }
        if (rawType == Instant.class) {
            return INSTANT;
        }
        if (rawType == Duration.class) {
            return Duration.ofSeconds(1);
        }
        if (rawType == URI.class) {
            return URI.create("https://example.org");
        }
        if (rawType == Optional.class) {
            return Optional.empty();
        }
        if (rawType == List.class || rawType == Set.class) {
            Type elementType = type instanceof ParameterizedType parameterizedType
                    ? parameterizedType.getActualTypeArguments()[0]
                    : Object.class;
            Object element = fixture(elementType, component, owner, stack);
            if (rawType == Set.class) {
                return element == null ? Set.of() : Set.of(element);
            }
            return element == null ? List.of() : List.of(element);
        }
        if (rawType == Map.class) {
            Type keyType = type instanceof ParameterizedType parameterizedType
                    ? parameterizedType.getActualTypeArguments()[0]
                    : String.class;
            Type valueType = type instanceof ParameterizedType parameterizedType
                    ? parameterizedType.getActualTypeArguments()[1]
                    : Object.class;
            Object key = fixture(keyType, component, owner, stack);
            Object value = fixture(valueType, component, owner, stack);
            return key == null || value == null ? Map.of() : Map.of(key, value);
        }
        if (rawType == byte[].class) {
            return new byte[] { 1 };
        }
        if (rawType.isArray()) {
            return Array.newInstance(rawType.getComponentType(), 0);
        }
        if (rawType.isEnum()) {
            Object[] constants = rawType.getEnumConstants();
            return constants.length == 0 ? null : constants[0];
        }
        if (rawType.isRecord()) {
            if (stack.contains(rawType)) {
                return null;
            }
            stack.add(rawType);
            try {
                RecordComponent[] components = rawType.getRecordComponents();
                Object[] arguments = new Object[components.length];
                for (int index = 0; index < components.length; index++) {
                    arguments[index] = fixture(components[index].getGenericType(), components[index], rawType, stack);
                }
                return rawType
                        .getConstructor(Stream.of(components).map(RecordComponent::getType).toArray(Class<?>[]::new))
                        .newInstance(arguments);
            } catch (ReflectiveOperationException | IllegalArgumentException exception) {
                return null;
            } finally {
                stack.remove(stack.size() - 1);
            }
        }
        if (rawType.isSealed()) {
            for (Class<?> permitted : rawType.getPermittedSubclasses()) {
                if (permitted.isRecord()) {
                    return fixture(permitted, component, owner, stack);
                }
            }
        }
        if (rawType == Object.class) {
            return new LinkedHashMap<>();
        }
        return null;
    }

    private static String stringFixture(RecordComponent component, Class<?> owner) throws Exception {
        String name = component.getName();
        String[] constants = switch (name) {
        case "type", "eventType" -> new String[] { "TYPE" };
        case "msgtype" -> new String[] { "MSGTYPE" };
        case "algorithm" -> new String[] { "ALGORITHM_NAME", "ALGORITHM" };
        case "method" -> new String[] { "METHOD_NAME", "METHOD" };
        default -> new String[0];
        };
        for (String constantName : constants) {
            try {
                Object value = owner.getField(constantName).get(null);
                if (value instanceof String string) {
                    return string;
                }
            } catch (NoSuchFieldException ignored) {
                // ignored
            }
        }
        return switch (owner.getSimpleName()) {
        case "UserId" -> "@alice:example.org";
        case "RoomId" -> "!room:example.org";
        case "RoomAlias" -> "#room:example.org";
        case "RoomIdOrAlias" -> "!room:example.org";
        case "EventId" -> "$event:example.org";
        case "DeviceId" -> "DEVICE_1";
        case "EmailAddress" -> "alice@example.org";
        default -> "value";
        };
    }

    private static Class<?> rawType(Type type) {
        if (type instanceof Class<?> clazz) {
            return clazz;
        }
        if (type instanceof ParameterizedType parameterizedType
                && parameterizedType.getRawType() instanceof Class<?> clazz) {
            return clazz;
        }
        return null;
    }
}
