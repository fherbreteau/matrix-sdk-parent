package io.github.fherbreteau.matrix_client.core.codec;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Replaces the type variables of a generic declaration by the arguments of a requested parameterized type. */
final class GenericTypes {

    private GenericTypes() {
    }

    static Map<TypeVariable<?>, Type> bindings(Class<?> rawType, ParameterizedType type) {
        TypeVariable<?>[] variables = rawType.getTypeParameters();
        Type[] arguments = type.getActualTypeArguments();
        Map<TypeVariable<?>, Type> bindings = new HashMap<>();
        for (int index = 0; index < variables.length; index++)
            bindings.put(variables[index], resolve(arguments[index], Map.of()));
        return bindings;
    }

    static Type resolve(Type type, Map<TypeVariable<?>, Type> bindings) {
        return switch (type) {
        case TypeVariable<?> variable -> bindings.getOrDefault(variable, variable);
        case WildcardType wildcard -> resolve(wildcard.getUpperBounds()[0], bindings);
        case ParameterizedType parameterized -> new Resolved(parameterized.getRawType(), parameterized.getOwnerType(),
                Arrays.stream(parameterized.getActualTypeArguments()).map(item -> resolve(item, bindings)).toList());
        default -> type;
        };
    }

    private record Resolved(Type rawType, Type ownerType, List<Type> arguments) implements ParameterizedType {
        @Override
        public Type[] getActualTypeArguments() {
            return arguments.toArray(Type[]::new);
        }

        @Override
        public Type getRawType() {
            return rawType;
        }

        @Override
        public Type getOwnerType() {
            return ownerType;
        }
    }
}
