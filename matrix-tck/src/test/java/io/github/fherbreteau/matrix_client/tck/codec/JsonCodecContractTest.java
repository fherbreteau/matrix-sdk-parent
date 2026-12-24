package io.github.fherbreteau.matrix_client.tck.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.account.RequestTokenResponse;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.room.Direction;

/** Reusable behavioral contract for JSON codec implementations. */
public abstract class JsonCodecContractTest {

    /** Returns the codec implementation under test. */
    protected abstract JsonCodec codec();

    @Test
    void decodesClassTargetFromJsonText() {
        assertThat(codec().deserialize("\"hello\"", String.class)).isEqualTo("hello");
    }

    @Test
    void decodesClassTargetFromUtf8Bytes() {
        byte[] json = "\"München\"".getBytes(StandardCharsets.UTF_8);

        assertThat(codec().deserialize(json, String.class)).isEqualTo("München");
    }

    @Test
    void decodesParameterizedTargetFromJsonText() {
        List<Integer> values = codec().deserialize("[1,2,3]", new TypeRef<List<Integer>>() {
        });

        assertThat(values).containsExactly(1, 2, 3);
    }

    @Test
    void decodesParameterizedTargetFromUtf8Bytes() {
        List<String> values = codec().deserialize("[\"é\"]".getBytes(StandardCharsets.UTF_8),
                new TypeRef<List<String>>() {
                });

        assertThat(values).containsExactly("é");
    }

    @Test
    void rejectsMalformedJson() {
        JsonCodec codec = codec();
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{", Object.class))
                .satisfies(exception -> {
                    assertThat(exception.getCode()).isEqualTo("SDK_BAD_RESPONSE");
                    assertThat(exception.getCause()).isNotNull();
                    assertThat(exception.getMessage()).doesNotContain("{");
                });
    }

    @Test
    void requestModeSerializesFractionalValuesCompactlyAndDeterministically() {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("fraction", new BigDecimal("1.25"));
        value.put("whole", new BigInteger("2"));

        assertThat(codec().serialize(value, JsonSerializationMode.REQUEST))
                .isEqualTo("{\"fraction\":1.25,\"whole\":2}");
    }

    @Test
    void serializationSortsKeysByUnicodeCodePointAndEscapesRequiredCharacters() {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("\uD800\uDC00", "line\nquote\"");
        value.put("\uE000", "plain");

        assertThat(codec().serialize(value, JsonSerializationMode.REQUEST))
                .isEqualTo("{\"\uE000\":\"plain\",\"\uD800\uDC00\":\"line\\nquote\\\"\"}");
    }

    @Test
    void strictModeSerializesCanonicalJsonIntegers() {
        Map<String, Object> value = Map.of("integer", 7L, "maximum", 9_007_199_254_740_991L);

        assertThat(codec().serialize(value, JsonSerializationMode.CANONICAL_JSON))
                .isEqualTo("{\"integer\":7,\"maximum\":9007199254740991}");
    }

    @Test
    void strictModeRejectsFractionalValues() {
        JsonCodec codec = codec();
        Map<String, Object> value = Map.of("fraction", 1.5);
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serialize(value, JsonSerializationMode.CANONICAL_JSON)).satisfies(exception -> {
                    assertThat(exception.getCode()).isEqualTo("M_BAD_JSON");
                    assertThat(exception.getMessage()).doesNotContain("1.5");
                });
    }

    @Test
    void strictModeRejectsIntegersOutsideSafeRange() {
        JsonCodec codec = codec();
        Map<String, Object> value = Map.of("integer", 9_007_199_254_740_992L);
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serialize(value, JsonSerializationMode.CANONICAL_JSON))
                .satisfies(exception -> assertThat(exception.getCode()).isEqualTo("M_BAD_JSON"));
    }

    @Test
    void strictModeRejectsNegativeZeroWhileRequestModeAllowsIt() {
        JsonCodec codec = codec();
        Map<String, Object> value = Map.of("zero", -0.0d);
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serialize(value, JsonSerializationMode.CANONICAL_JSON))
                .satisfies(exception -> assertThat(exception.getCode()).isEqualTo("M_BAD_JSON"));
        assertThat(codec.serialize(value, JsonSerializationMode.REQUEST)).isEqualTo("{\"zero\":0}");
    }

    @Test
    void rejectsNonFiniteNumbersInRequestMode() {
        JsonCodec codec = codec();
        Map<String, Object> value = Map.of("value", Double.NaN);
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serialize(value, JsonSerializationMode.REQUEST))
                .satisfies(exception -> assertThat(exception.getCode()).isEqualTo("M_BAD_JSON"));
    }

    @Test
    void requestSerializationReturnsUtf8Bytes() {
        byte[] actual = codec().serializeToBytes(Map.of("name", "München"), JsonSerializationMode.REQUEST);

        assertThat(actual).containsExactly("{\"name\":\"München\"}".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void byteSerializationMatchesStringSerialization() {
        Map<String, Object> value = Map.of("z", 1, "a", "é");

        assertThat(codec().serializeToBytes(value, JsonSerializationMode.REQUEST)).containsExactly(
                codec().serialize(value, JsonSerializationMode.REQUEST).getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void serializesExplicitClosedEnumWireTokens() {
        assertThat(codec().serialize(Membership.KNOCK)).isEqualTo("\"knock\"");
        assertThat(codec().serialize(Direction.FORWARD)).isEqualTo("\"f\"");
    }

    @Test
    void deserializesExplicitClosedEnumWireTokensAndRejectsUnknownValues() {
        JsonCodec codec = codec();
        assertThat(codec.deserialize("\"knock\"", Membership.class)).isEqualTo(Membership.KNOCK);
        assertThat(codec.deserialize("\"f\"", Direction.class)).isEqualTo(Direction.FORWARD);
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"mystery\"", Membership.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"forward\"", Direction.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("1", Membership.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("true", Direction.class));
    }

    @Test
    void publicRecordComponentsAndSerializedShapeRequireExplicitReview() {
        assertThat(RequestTokenResponse.class.getRecordComponents()).extracting("name").containsExactly("sid",
                "submitUrl");
        assertThat(RequestTokenResponse.class.getDeclaredConstructors())
                .anyMatch(constructor -> constructor.getParameterTypes().length == 2);

        RequestTokenResponse response = new RequestTokenResponse("session", null);
        String json = codec().serialize(response);

        assertThat(json).isEqualTo("{\"sid\":\"session\",\"submit_url\":null}");
        assertThat(codec().deserialize(json, RequestTokenResponse.class)).isEqualTo(response);
    }

    @Test
    void serializationDoesNotMutateCallerCollections() {
        List<Object> list = new ArrayList<>(List.of("item", 1));
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("items", list);
        Map<String, Object> before = new LinkedHashMap<>(map);
        List<Object> listBefore = new ArrayList<>(list);

        codec().serialize(map, JsonSerializationMode.REQUEST);

        assertThat(map).isEqualTo(before);
        assertThat(list).containsExactlyElementsOf(listBefore);
    }

    @Test
    void decodesSupportedParameterizedShapesWithRequestedTypes() {
        JsonCodec codec = codec();
        assertThat(codec.deserialize("[1,2]", new TypeRef<List<Integer>>() {
        })).containsExactly(1, 2);
        assertThat(codec.deserialize("[\"a\"]", new TypeRef<java.util.Set<String>>() {
        })).containsExactly("a");
        assertThat(codec.deserialize("{\"k\":1}", new TypeRef<Map<String, Integer>>() {
        })).containsEntry("k", 1);
        assertThat(codec.deserialize("[\"x\"]", new TypeRef<java.util.Collection<String>>() {
        })).containsExactly("x");
    }

    @Test
    void rejectsUnsupportedParameterizedShapesExplicitly() {
        JsonCodec codec = codec();
        TypeRef<java.util.Optional<String>> optional = new TypeRef<>() {
        };
        TypeRef<java.util.Queue<String>> queue = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", optional));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", queue));
    }

    @Test
    void absentDeclaredOptionalPropertyIsNotCapturedAsExtraProperty() {
        AuthenticationData data = codec().deserialize("{\"type\":\"m.login.password\",\"password\":\"pw\"}",
                AuthenticationData.class);

        assertThat(data.type()).isEqualTo("m.login.password");
        assertThat(data.session()).isNull();
        assertThat(data.otherProperties()).containsExactly(Map.entry("password", "pw"));
    }

    @Test
    void rejectsFractionalAndOutOfRangeIntegralTargets() {
        JsonCodec codec = codec();
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("1.5", Integer.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("2147483648", Integer.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("9223372036854775808", Long.class));
        assertThat(codec.deserialize("2147483647", Integer.class)).isEqualTo(Integer.MAX_VALUE);
        assertThat(codec.deserialize("-2147483648", Integer.class)).isEqualTo(Integer.MIN_VALUE);
    }

    @Test
    void doesNotInferScalarRecordSemanticsForArbitraryOneComponentRecords() {
        JsonCodec codec = codec();
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"value\"", NonIdentifierRecord.class));
        assertThat(codec.deserialize("\"@alice:example.org\"", UserId.class))
                .isEqualTo(new UserId("@alice:example.org"));
    }

    /** A one-component record that is not an SDK identifier: scalar decoding must not construct it. */
    public record NonIdentifierRecord(String value) {
    }
}
