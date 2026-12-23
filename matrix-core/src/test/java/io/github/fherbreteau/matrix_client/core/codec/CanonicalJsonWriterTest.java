package io.github.fherbreteau.matrix_client.core.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;

class CanonicalJsonWriterTest {

    @Test
    void writesCompactEscapedJsonWithUnicodeCodePointOrdering() {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("\uE000", "\n/");
        value.put("\uD800\uDC00", "é");
        assertThat(CanonicalJsonWriter.write(value)).isEqualTo("{\"\":\"\\n/\",\"𐀀\":\"é\"}");
    }

    @Test
    void requestAllowsFloatsAndNormalizesIntegralRepresentations() {
        assertThat(CanonicalJsonWriter.write(List.of(new BigDecimal("1.00"), 1.5d, new BigInteger("5"))))
                .isEqualTo("[1,1.5,5]");
        assertThat(CanonicalJsonWriter.write(-0.0d)).isEqualTo("0");
    }

    @Test
    void strictModeEnforcesCanonicalJsonNumberRestrictions() {
        assertThat(CanonicalJsonWriter.write(9_007_199_254_740_991L, JsonSerializationMode.CANONICAL_JSON))
                .isEqualTo("9007199254740991");
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(
                () -> CanonicalJsonWriter.write(9_007_199_254_740_992L, JsonSerializationMode.CANONICAL_JSON));
        assertThat(CanonicalJsonWriter.write(1.0f, JsonSerializationMode.CANONICAL_JSON)).isEqualTo("1");
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> CanonicalJsonWriter.write(1.5f, JsonSerializationMode.CANONICAL_JSON));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> CanonicalJsonWriter.write(-0.0d, JsonSerializationMode.CANONICAL_JSON));
    }

    @Test
    void rejectsUnsupportedValuesAndInvalidMapKeysWithoutMutatingInput() {
        Map<Object, Object> invalidKey = Map.of(1, "value");
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("z", List.of(2));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> CanonicalJsonWriter.write(invalidKey));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> CanonicalJsonWriter.write(new Object()));
        CanonicalJsonWriter.write(input);
        assertThat(input.keySet()).containsExactly("z");
    }

    @Test
    void coversAllNumberKindsAndStringEscapeBranches() {
        assertThat(CanonicalJsonWriter.write(List.of((byte) 1, (short) 2, 3, 4L, new BigInteger("5"),
                new BigDecimal("6"), 1.5d, 2.5f, Double.NaN == 0 ? 0 : 7.5d))).isEqualTo("[1,2,3,4,5,6,1.5,2.5,7.5]");
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> CanonicalJsonWriter.write(Double.NaN, JsonSerializationMode.REQUEST));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> CanonicalJsonWriter.write(Float.POSITIVE_INFINITY, JsonSerializationMode.REQUEST));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> CanonicalJsonWriter.write(-0.0f, JsonSerializationMode.CANONICAL_JSON));
        assertThat(CanonicalJsonWriter.write(new BigDecimal("-0.0"))).isEqualTo("0");
        assertThat(CanonicalJsonWriter.write("\"\\\b\f\n\r\t\u0001")).isEqualTo("\"\\\"\\\\\\b\\f\\n\\r\\t\\u0001\"");
        assertThat(CanonicalJsonWriter.write(Map.of("b", 1, "a", 2))).isEqualTo("{\"a\":2,\"b\":1}");
        assertThat(CanonicalJsonWriter.write(Map.of("\uD800\uDC00", 1, "\uE000", 2)))
                .isEqualTo("{\"\uE000\":2,\"\uD800\uDC00\":1}");
    }
}
