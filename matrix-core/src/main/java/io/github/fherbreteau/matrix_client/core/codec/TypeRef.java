package io.github.fherbreteau.matrix_client.core.codec;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Objects;
import java.lang.reflect.GenericArrayType;

/**
 * Captures a generic Java type so it can be supplied to a {@link JsonCodec} without losing type arguments.
 *
 * <p>
 * Create an anonymous subclass with the desired type, for example {@code new TypeRef<List<UserId>>() {}}. Instances are
 * immutable and may be reused between deserialization calls.
 *
 * <p>
 * This SDK abstraction has no direct Matrix specification counterpart.
 *
 * @param <T> represented Java type
 */
public abstract class TypeRef<T> {

    private final Type type;

    /**
     * Captures the type parameter declared by the anonymous subclass.
     *
     * @throws IllegalStateException if the subclass does not directly declare a type parameter
     */
    protected TypeRef() {
        Type superclass = getClass().getGenericSuperclass();
        if (!(superclass instanceof ParameterizedType parameterizedType)
                || parameterizedType.getRawType() != TypeRef.class) {
            throw new IllegalStateException("TypeRef must be created as an anonymous parameterized subclass");
        }
        type = Objects.requireNonNull(parameterizedType.getActualTypeArguments()[0]);
        validate(type);
    }

    private TypeRef(Type type) {
        this.type = Objects.requireNonNull(type, "type");
        validate(type);
    }

    private static final class ResolvedTypeRef<T> extends TypeRef<T> {
        private ResolvedTypeRef(Type type) {
            super(type);
        }
    }

    /**
     * Creates a type token for a JDK type, typically a parameterized type built by a codec or library adapter.
     *
     * @param type JDK type to capture
     * @param <T>  represented type
     * @return a type token for {@code type}
     * @throws NullPointerException     if {@code type} is {@code null}
     * @throws IllegalArgumentException if {@code type} contains an unresolved type variable
     */
    public static <T> TypeRef<T> of(Type type) {
        return new ResolvedTypeRef<>(type);
    }

    /**
     * Returns the captured JDK type, including its generic arguments.
     *
     * @return captured type
     */
    public final Type type() {
        return type;
    }

    /**
     * Creates a type token for a non-parameterized class.
     *
     * @param type class to capture
     * @param <T>  represented type
     * @return a type token for {@code type}
     * @throws NullPointerException if {@code type} is {@code null}
     */
    public static <T> TypeRef<T> of(Class<T> type) {
        Objects.requireNonNull(type, "type");
        return new ResolvedTypeRef<>(type);
    }

    private void validate(Type capturedType) {
        if (containsTypeVariable(capturedType)) {
            throw new IllegalArgumentException("TypeRef must not contain unresolved type variables");
        }
    }

    @SuppressWarnings("java:S3776")
    private static boolean containsTypeVariable(Type type) {
        if (type instanceof TypeVariable<?>) {
            return true;
        }
        if (type instanceof ParameterizedType parameterizedType) {
            for (Type argument : parameterizedType.getActualTypeArguments()) {
                if (containsTypeVariable(argument)) {
                    return true;
                }
            }
            return parameterizedType.getOwnerType() != null && containsTypeVariable(parameterizedType.getOwnerType());
        } else if (type instanceof GenericArrayType genericArrayType) {
            return containsTypeVariable(genericArrayType.getGenericComponentType());
        } else if (type instanceof WildcardType wildcardType) {
            for (Type bound : wildcardType.getLowerBounds()) {
                if (containsTypeVariable(bound)) {
                    return true;
                }
            }
            for (Type bound : wildcardType.getUpperBounds()) {
                if (containsTypeVariable(bound)) {
                    return true;
                }
            }
        }
        return false;
    }
}
