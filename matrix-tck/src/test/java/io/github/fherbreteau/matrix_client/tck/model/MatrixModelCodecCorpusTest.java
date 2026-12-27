package io.github.fherbreteau.matrix_client.tck.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.jackson2.Jackson2JsonCodec;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;
import io.github.fherbreteau.matrix_client.model.events.ClientEvent;
import io.github.fherbreteau.matrix_client.model.events.ClientEventWithoutRoomId;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.push.PushAction;

/** Exercises public model JSON shapes with the currently implemented codec. */
class MatrixModelCodecCorpusTest {

    private static final String ROOT_PACKAGE = "io.github.fherbreteau.matrix_client.model";
    private static final String ROOT_PATH = ROOT_PACKAGE.replace('.', '/');
    private static final String SHAPE_SNAPSHOT = "record-shapes.properties";
    private static final Instant INSTANT = Instant.parse("2026-01-01T00:00:00Z");
    private final JsonCodec codec = new Jackson2JsonCodec();

    @TestFactory
    Stream<DynamicTest> publicModelRecordsRoundTripThroughJsonCodec() throws Exception {
        Path packageDirectory = modelClassDirectory();
        try (Stream<Path> paths = Files.walk(packageDirectory)) {
            return paths.filter(Files::isRegularFile).filter(path -> path.toString().endsWith(".class"))
                    .filter(path -> !path.getFileName().toString().contains("$")).map(this::loadClass)
                    .filter(type -> Modifier.isPublic(type.getModifiers()) && type.isRecord())
                    .filter(type -> type.getEnclosingClass() == null || Modifier.isPublic(type.getModifiers()))
                    // Written as its raw content, without the type, so it cannot be decoded from its own JSON
                    .filter(type -> type != UnknownEventContent.class)
                    .filter(type -> Stream.of(type.getRecordComponents())
                            .noneMatch(component -> containsSealedType(component.getGenericType(), new ArrayList<>())))
                    .map(type -> DynamicTest.dynamicTest(type.getPackageName() + "." + type.getSimpleName(),
                            () -> roundTrip(type)))
                    .toList().stream();
        }
    }

    @TestFactory
    Stream<DynamicTest> publicModelRecordShapesMatchCompatibilitySnapshot() throws Exception {
        Properties expected = loadShapeSnapshot();
        Path packageDirectory = modelClassDirectory();
        try (Stream<Path> paths = Files.walk(packageDirectory)) {
            return paths.filter(Files::isRegularFile).filter(path -> path.toString().endsWith(".class"))
                    .filter(path -> !path.getFileName().toString().contains("$")).map(this::loadClass)
                    .filter(type -> Modifier.isPublic(type.getModifiers()) && type.isRecord())
                    .filter(type -> type.getEnclosingClass() == null || Modifier.isPublic(type.getModifiers()))
                    .filter(type -> Stream.of(type.getRecordComponents())
                            .noneMatch(component -> containsSealedType(component.getGenericType(), new ArrayList<>())))
                    .map(type -> DynamicTest.dynamicTest(type.getName(), () -> assertRecordShape(type, expected)))
                    .toList().stream();
        }
    }

    @TestFactory
    Stream<DynamicTest> publicModelEnumsRoundTripThroughJsonCodec() throws Exception {
        Path packageDirectory = modelClassDirectory();
        try (Stream<Path> paths = Files.walk(packageDirectory)) {
            return paths.filter(Files::isRegularFile).filter(path -> path.toString().endsWith(".class"))
                    .filter(path -> !path.getFileName().toString().contains("$")).map(this::loadClass)
                    .filter(type -> Modifier.isPublic(type.getModifiers()) && type.isEnum())
                    .filter(ProtocolEnumValue.class::isAssignableFrom)
                    .map(type -> DynamicTest.dynamicTest(type.getPackageName() + "." + type.getSimpleName(), () -> {
                        for (Object value : type.getEnumConstants()) {
                            String json = codec.serialize(value);
                            assertThat(codec.deserialize(json, type)).isEqualTo(value);
                        }
                    })).toList().stream();
        }
    }

    private void roundTrip(Class<?> type) throws Exception {
        RecordComponent[] components = type.getRecordComponents();
        Object[] arguments = new Object[components.length];
        for (int index = 0; index < components.length; index++) {
            arguments[index] = fixture(components[index].getGenericType(), components[index], type, new ArrayList<>());
        }
        Constructor<?> constructor = Stream.of(type.getDeclaredConstructors())
                .filter(candidate -> candidate.getParameterCount() == components.length).findFirst()
                .orElseThrow(() -> new AssertionError("No canonical constructor for " + type.getName()));
        constructor.setAccessible(true);
        Object value;
        try {
            value = constructor.newInstance(arguments);
        } catch (ReflectiveOperationException | IllegalArgumentException exception) {
            throw new AssertionError("Could not build a JSON fixture for " + type.getName(), exception);
        }
        String json = codec.serialize(value);
        Object decoded;
        try {
            decoded = codec.deserialize(json, TypeRef.of(type));
        } catch (RuntimeException exception) {
            throw new AssertionError("Could not decode " + type.getName() + " from " + json, exception);
        }
        assertThat(decoded).as("decode of %s via %s", type.getName(), json).isNotNull();
    }

    private void assertRecordShape(Class<?> type, Properties expected) throws Exception {
        RecordComponent[] components = type.getRecordComponents();
        Object[] arguments = new Object[components.length];
        for (int index = 0; index < components.length; index++) {
            arguments[index] = fixture(components[index].getGenericType(), components[index], type, new ArrayList<>());
        }
        Constructor<?> constructor = Stream.of(type.getDeclaredConstructors())
                .filter(candidate -> candidate.getParameterCount() == components.length).findFirst()
                .orElseThrow(() -> new AssertionError("No canonical constructor for " + type.getName()));
        constructor.setAccessible(true);
        Object value = constructor.newInstance(arguments);
        String json = codec.serialize(value);
        String shape = shapeOf(type, json);
        String expectedShape = expected.getProperty(type.getName());
        assertThat(expectedShape).as("compatibility snapshot entry for %s", type.getName()).isNotNull();
        assertThat(shape).as("record components and serialized JSON keys of %s", type.getName())
                .isEqualTo(expectedShape);
    }

    private static String shapeOf(Class<?> type, String json) throws NoSuchAlgorithmException {
        StringBuilder shape = new StringBuilder();
        for (RecordComponent component : type.getRecordComponents()) {
            shape.append(component.getName()).append('\n');
        }
        shape.append(json).append('\n');
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(shape.toString().getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder(hash.length * 2);
        for (byte item : hash) {
            hex.append(Character.forDigit((item >> 4) & 0xF, 16));
            hex.append(Character.forDigit(item & 0xF, 16));
        }
        return hex.toString();
    }

    private static Properties loadShapeSnapshot() throws Exception {
        Properties properties = new Properties();
        try (var input = MatrixModelCodecCorpusTest.class.getResourceAsStream("/" + SHAPE_SNAPSHOT)) {
            assertThat(input).as("compatibility snapshot %s", SHAPE_SNAPSHOT).isNotNull();
            properties.load(input);
        }
        return properties;
    }

    private static Object fixture(Type type, RecordComponent component, Class<?> owner, List<Class<?>> stack)
            throws Exception {
        Class<?> rawType = rawType(type);
        if (rawType == null) {
            return null;
        }
        if (rawType == String.class) {
            if (component.getName().equals("baseUrl") || component.getName().equals("url")) {
                return "https://example.org";
            }
            if (component.getName().equals("type") && owner.getEnclosingClass() != null) {
                for (var field : owner.getFields()) {
                    if (field.getName().equals("TYPE") && field.getType() == String.class) {
                        return (String) field.get(null);
                    }
                }
            }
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
            return 1.25f;
        }
        if (rawType == double.class || rawType == Double.class) {
            return 1.25d;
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
        if (type instanceof ParameterizedType parameterizedType && parameterizedType.getRawType() == Class.class) {
            return null;
        }
        if (rawType == List.class || rawType == Set.class) {
            Type elementType = type instanceof ParameterizedType p ? p.getActualTypeArguments()[0] : Object.class;
            Object element = fixture(elementType, component, owner, stack);
            if (rawType == Set.class) {
                return element == null ? Set.of() : Set.of(element);
            }
            return element == null ? List.of() : List.of(element);
        }
        if (rawType == Map.class) {
            Type keyType = type instanceof ParameterizedType p ? p.getActualTypeArguments()[0] : String.class;
            Type valueType = type instanceof ParameterizedType p ? p.getActualTypeArguments()[1] : Object.class;
            Object key = fixture(keyType, component, owner, stack);
            Object value = fixture(valueType, component, owner, stack);
            if (!(key instanceof String) || value == null) {
                return Map.of();
            }
            return Map.of(key, value);
        }
        if (rawType == byte[].class) {
            return new byte[] { 1 };
        }
        if (rawType.isArray()) {
            return Array.newInstance(rawType.getComponentType(), 0);
        }
        if (rawType.isEnum()) {
            Object[] values = rawType.getEnumConstants();
            return values.length == 0 ? null : values[0];
        }
        if (rawType.isRecord()) {
            if (!Modifier.isPublic(rawType.getModifiers()) || stack.contains(rawType)) {
                return null;
            }
            stack.add(rawType);
            try {
                RecordComponent[] nested = rawType.getRecordComponents();
                Object[] values = new Object[nested.length];
                for (int index = 0; index < nested.length; index++) {
                    values[index] = fixture(nested[index].getGenericType(), nested[index], rawType, stack);
                }
                Constructor<?> nestedConstructor = Stream.of(rawType.getDeclaredConstructors())
                        .filter(candidate -> candidate.getParameterCount() == nested.length).findFirst()
                        .orElseThrow(() -> new AssertionError("No canonical constructor for " + rawType.getName()));
                nestedConstructor.setAccessible(true);
                return nestedConstructor.newInstance(values);
            } finally {
                stack.remove(stack.size() - 1);
            }
        }
        if (rawType.isSealed()) {
            if (rawType.getName().endsWith("IdentityServer$BaseUrl")) {
                Class<?> url = Class
                        .forName("io.github.fherbreteau.matrix_client.model.events.account.IdentityServer$BaseUrl$Url");
                return url.getConstructor(URI.class).newInstance(URI.create("https://example.org"));
            }
            if (rawType.getName().endsWith("LoginRequest$Identifier")) {
                Class<?> identifier = Class
                        .forName("io.github.fherbreteau.matrix_client.model.auth.LoginRequest$UserIdentifier");
                return identifier.getConstructor(String.class).newInstance("@alice:example.org");
            }
            if (rawType.getName().endsWith("PushAction")) {
                Class<?> notify = Class.forName("io.github.fherbreteau.matrix_client.model.push.PushAction$Notify");
                return notify.getDeclaredConstructor().newInstance();
            }
            for (Class<?> permitted : rawType.getPermittedSubclasses()) {
                if (!permitted.isRecord()) {
                    continue;
                }
                if (rawType.isAssignableFrom(PushAction.class) && permitted.isAssignableFrom(PushAction.Notify.class)) {
                    return permitted.getDeclaredConstructor().newInstance();
                }
                RecordComponent[] permittedComponents = permitted.getRecordComponents();
                Object[] values = new Object[permittedComponents.length];
                for (int index = 0; index < permittedComponents.length; index++) {
                    values[index] = fixture(permittedComponents[index].getGenericType(), permittedComponents[index],
                            permitted, stack);
                }
                Constructor<?> permittedConstructor = Stream.of(permitted.getDeclaredConstructors())
                        .filter(candidate -> candidate.getParameterCount() == permittedComponents.length).findFirst()
                        .orElseThrow(() -> new AssertionError("No canonical constructor for " + permitted.getName()));
                permittedConstructor.setAccessible(true);
                return permittedConstructor.newInstance(values);
            }
        }
        if (rawType == Object.class) {
            if (owner == ClientEvent.class || owner == ClientEventWithoutRoomId.class)
                return new LinkedHashMap<String, Object>();
            return new LinkedHashMap<>();
        }
        if (rawType.isInterface() || Modifier.isAbstract(rawType.getModifiers())) {
            return null;
        }
        return null;
    }

    private static String stringFixture(RecordComponent component, Class<?> owner) throws Exception {
        List<String> candidates = switch (component.getName()) {
        case "type", "eventType" -> List.of("TYPE");
        case "msgtype" -> List.of("MSGTYPE");
        case "algorithm" -> List.of("ALGORITHM_NAME", "ALGORITHM");
        case "method" -> List.of("METHOD_NAME", "METHOD");
        default -> List.of();
        };
        for (String constantName : candidates) {
            try {
                Object value = owner.getField(constantName).get(null);
                if (value instanceof String string) {
                    return string;
                }
            } catch (NoSuchFieldException ignored) {
                // Try the next protocol discriminator constant.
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

    private static boolean containsSealedType(Type type, List<Type> visited) {
        if (visited.contains(type)) {
            return false;
        }
        visited.add(type);
        Class<?> raw = rawType(type);
        if (raw == null) {
            return false;
        }
        if (raw.isSealed()) {
            return true;
        }
        if (type instanceof ParameterizedType parameterizedType) {
            for (Type argument : parameterizedType.getActualTypeArguments()) {
                if (containsSealedType(argument, visited)) {
                    return true;
                }
            }
        }
        if (raw.isRecord()) {
            for (RecordComponent nested : raw.getRecordComponents()) {
                if (containsSealedType(nested.getGenericType(), visited)) {
                    return true;
                }
            }
        }
        return false;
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

    private static Path modelClassDirectory() throws Exception {
        URL resource = UserId.class.getResource("UserId.class");
        if (resource == null) {
            throw new AssertionError("Unable to locate compiled model classes");
        }
        String externalForm = resource.toExternalForm();
        String rootResource = ROOT_PATH + "/UserId.class";
        int resourceStart = externalForm.lastIndexOf(rootResource);
        if (resourceStart < 0) {
            throw new AssertionError("Unexpected model class resource URL: " + externalForm);
        }
        String classpathRoot = URLDecoder.decode(externalForm.substring(0, resourceStart), StandardCharsets.UTF_8);
        if (classpathRoot.startsWith("jar:")) {
            URI jarFileSystemUri = URI.create(classpathRoot.substring(0, classpathRoot.indexOf('!')));
            FileSystem fileSystem;
            try {
                fileSystem = FileSystems.getFileSystem(jarFileSystemUri);
            } catch (FileSystemNotFoundException exception) {
                fileSystem = FileSystems.newFileSystem(jarFileSystemUri, Map.of());
            }
            return fileSystem.getPath("/" + ROOT_PATH);
        }
        if (classpathRoot.startsWith("file:")) {
            return Path.of(URI.create(classpathRoot)).resolve(ROOT_PATH);
        }
        throw new AssertionError("Unsupported model class resource URL: " + externalForm);
    }

    private Class<?> loadClass(Path path) {
        String relative = modelClassDirectoryUnchecked().relativize(path).toString();
        String className = ROOT_PACKAGE + "."
                + relative.substring(0, relative.length() - 6).replace('/', '.').replace('\\', '.');
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException exception) {
            throw new AssertionError("Unable to load model class " + className, exception);
        }
    }

    private Path modelClassDirectoryUnchecked() {
        try {
            return modelClassDirectory();
        } catch (Exception exception) {
            throw new AssertionError("Unable to locate compiled model classes", exception);
        }
    }
}
