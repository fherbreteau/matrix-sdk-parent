package io.github.fherbreteau.matrix_client.core.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class TypeRefTest {

    @Test
    void capturesNestedParameterizedTypes() {
        TypeRef<Map<String, List<Integer>>> type = new TypeRef<>() {
        };

        assertThat(type.type()).isInstanceOf(ParameterizedType.class);
        ParameterizedType mapType = (ParameterizedType) type.type();
        assertThat(mapType.getRawType()).isEqualTo(Map.class);
        assertThat(mapType.getActualTypeArguments()[0]).isEqualTo(String.class);
        assertThat(mapType.getActualTypeArguments()[1]).isInstanceOf(ParameterizedType.class);
    }

    @Test
    void createsTokenFromClass() {
        TypeRef<String> type = TypeRef.of(String.class);

        assertThat(type.type()).isEqualTo(String.class);
    }

    @Test
    void createsTokenFromReflectiveType() {
        Type captured = new TypeRef<List<String>>() {
        }.type();

        assertThat(TypeRef.of(captured).type()).isEqualTo(captured);
    }

    @Test
    void rejectsUnresolvedTypeVariables() {
        assertThatExceptionOfType(IllegalArgumentException.class)
                .isThrownBy(() -> TypeRef.of(GenericHolder.class.getTypeParameters()[0]));
    }

    @Test
    void rejectsTypeVariablesCapturedThroughAnIntermediateSubclass() {
        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(GenericStringTypeRef::new);
    }

    private static final class GenericHolder<T> {
    }

    private static class IntermediateTypeRef<T> extends TypeRef<T> {
    }

    private static final class GenericStringTypeRef extends IntermediateTypeRef<String> {
    }
}
