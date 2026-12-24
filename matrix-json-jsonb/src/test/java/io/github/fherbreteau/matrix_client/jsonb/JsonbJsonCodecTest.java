package io.github.fherbreteau.matrix_client.jsonb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.call.CallVersion;
import io.github.fherbreteau.matrix_client.model.presence.Presence;
import io.github.fherbreteau.matrix_client.model.push.PushValue;

class JsonbJsonCodecTest {

    private final JsonbJsonCodec codec = new JsonbJsonCodec();

    private record Fixture(String displayName, Map<String, Object> otherProperties) {
    }

    private enum WireState implements ProtocolEnumValue {
        READY("ready");

        private final String wireValue;

        WireState(String wireValue) {
            this.wireValue = wireValue;
        }

        @Override
        public String wireValue() {
            return wireValue;
        }

        @Override
        public String toString() {
            return wireValue;
        }
    }

    private record Values(int count, long total, boolean active, double ratio, float score) {
    }

    @Test
    void parsesGenericTypesAndWireNames() {
        List<String> values = codec.deserialize("[\"one\",\"two\"]", new TypeRef<List<String>>() {
        });
        assertThat(values).containsExactly("one", "two");
    }

    @Test
    void serializesRecordsAndFlattensExtraProperties() {
        assertThat(codec.serialize(new Fixture("A room", Map.of("custom", true))))
                .isEqualTo("{\"custom\":true,\"display_name\":\"A room\"}");
        assertThat(codec.serialize(Presence.ONLINE)).isEqualTo("\"online\"");
    }

    @Test
    void serializesAndDeserializesUtf8AndModes() {
        byte[] bytes = codec.serializeToBytes("München");
        assertThat(new String(bytes, java.nio.charset.StandardCharsets.UTF_8)).isEqualTo("\"München\"");
        assertThat(codec.deserialize("\"@alice:example.org\"", UserId.class).toString())
                .isEqualTo("@alice:example.org");
        assertThat(codec.serialize(Map.of("n", 1.5), JsonSerializationMode.REQUEST)).isEqualTo("{\"n\":1.5}");
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serialize(Map.of("n", 1.5), JsonSerializationMode.CANONICAL_JSON));
    }

    @Test
    void convertsPrimitiveFieldsAliasesEnumsAndNestedCollections() {
        Values values = codec.deserialize(
                "{\"count\":3,\"total\":922337203685477580," + "\"active\":true,\"ratio\":1.25,\"score\":2.5}",
                Values.class);
        assertThat(values).isEqualTo(new Values(3, 922337203685477580L, true, 1.25, 2.5f));
        assertThat(codec.deserialize("\"ready\"", WireState.class)).isSameAs(WireState.READY);

        Map<String, List<Integer>> nested = codec.deserialize("{\"values\":[1,2]}",
                new TypeRef<Map<String, List<Integer>>>() {
                });
        assertThat(nested).containsEntry("values", List.of(1, 2));
        Map<String, Integer> integers = codec.deserialize("{\"one\":1}", new TypeRef<Map<String, Integer>>() {
        });
        assertThat(integers).containsEntry("one", 1);
    }

    @Test
    void convertsUntypedJsonValuesAndRecordExtras() {
        Map<String, Object> value = codec.deserialize(
                "{\"text\":\"x\",\"truth\":true,"
                        + "\"falsehood\":false,\"whole\":2,\"decimal\":2.5,\"items\":[null,{\"x\":1}]}",
                new TypeRef<Map<String, Object>>() {
                });
        assertThat(value).containsEntry("text", "x").containsEntry("truth", true).containsEntry("falsehood", false)
                .containsEntry("whole", new BigInteger("2")).containsEntry("decimal", new BigDecimal("2.5"));
        assertThat(value.get("items")).isEqualTo(Arrays.asList(null, Map.of("x", BigInteger.ONE)));

        Fixture fixture = codec.deserialize("{\"display_name\":\"Room\",\"custom\":7}", Fixture.class);
        assertThat(fixture.displayName()).isEqualTo("Room");
        assertThat(fixture.otherProperties()).containsEntry("custom", BigInteger.valueOf(7));
    }

    @Test
    void serializesSupportedValuesAndRejectsUnsupportedValues() {
        assertThat(codec.serialize(URI.create("https://example.org"))).isEqualTo("\"https://example.org\"");
        assertThat(codec.serialize(Instant.parse("2025-01-01T00:00:00Z"))).isEqualTo("\"2025-01-01T00:00:00Z\"");
        assertThat(codec.serialize(new int[] { 1, 2 })).isEqualTo("[1,2]");
        assertThat(codec.serialize(List.of("a", "b"))).isEqualTo("[\"a\",\"b\"]");
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.serialize(new Object()));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", Integer.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"unknown\"", WireState.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("1", WireState.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("true", WireState.class));
    }

    @Test
    void registersProviderWithServiceLoader() {
        assertThat(ServiceLoader.load(JsonCodec.class).stream().map(ServiceLoader.Provider::get))
                .anyMatch(provider -> provider.getClass() == JsonbJsonCodec.class);
    }

    @Test
    void coversByteArrayDeserializationAndParameterizedShapes() {
        assertThat(codec.deserialize("\"@alice:example.org\"".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                UserId.class)).isEqualTo(new UserId("@alice:example.org"));
        assertThat(codec.deserialize("[1,2]".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                new TypeRef<List<Integer>>() {
                })).containsExactly(1, 2);
        assertThat(codec.deserialize("[\"a\",\"b\"]", new TypeRef<java.util.Set<String>>() {
        })).containsExactlyInAnyOrder("a", "b");
        assertThat(codec.deserialize("[\"x\"]", new TypeRef<java.util.Collection<String>>() {
        })).containsExactly("x");
        assertThat(codec.deserialize("[\"x\"]", new TypeRef<Iterable<String>>() {
        })).containsExactly("x");
        assertThat(codec.deserialize("{\"k\":1}", new TypeRef<Map<String, Integer>>() {
        })).containsEntry("k", 1);
        TypeRef<java.util.Optional<String>> optional = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", optional));
        assertThat(codec.deserialize("null", new TypeRef<java.util.List<String>>() {
        })).isNull();
        assertThat(codec.deserialize("null", new TypeRef<java.util.Map<String, String>>() {
        })).isNull();
        assertThat(codec.deserialize("null", new TypeRef<java.util.Set<String>>() {
        })).isNull();
    }

    @Test
    void coversScalarRecordsPrimitiveTargetsAndRecordExtras() {
        assertThat(codec.deserialize("\"@alice:example.org\"", UserId.class))
                .isEqualTo(new UserId("@alice:example.org"));
        assertThat(codec.deserialize("42", Integer.class)).isEqualTo(42);
        assertThat(codec.deserialize("42", Long.class)).isEqualTo(42L);
        assertThat(codec.deserialize("true", Boolean.class)).isTrue();
        assertThat(codec.deserialize("1.5", Double.class)).isEqualTo(1.5d);
        assertThat(codec.deserialize("1.5", Float.class)).isEqualTo(1.5f);
        assertThat(codec.deserialize("\"ready\"", WireState.class).wireValue()).isEqualTo("ready");
        Fixture withExtras = codec.deserialize("{\"display_name\":\"Room\",\"custom\":7,\"nested\":{\"x\":1}}",
                Fixture.class);
        assertThat(withExtras.displayName()).isEqualTo("Room");
        assertThat(withExtras.otherProperties()).containsEntry("custom", BigInteger.valueOf(7));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"value\"", Fixture.class));
    }

    @Test
    void coversParameterizedRecordAndToJsonValueNodeBranches() {
        record Wrapper(String name, int count) {
        }
        Wrapper wrapper = codec.deserialize("{\"name\":\"w\",\"count\":3}", new TypeRef<Wrapper>() {
        });
        assertThat(wrapper).isEqualTo(new Wrapper("w", 3));
        record GenericWrapper(java.util.List<String> items) {
        }
        GenericWrapper generic = codec.deserialize("{\"items\":[\"a\",\"b\"]}", new TypeRef<GenericWrapper>() {
        });
        assertThat(generic.items()).containsExactly("a", "b");
        record MapWrapper(java.util.Map<String, Integer> counts) {
        }
        MapWrapper mapWrapper = codec.deserialize("{\"counts\":{\"x\":1,\"y\":2}}", new TypeRef<MapWrapper>() {
        });
        assertThat(mapWrapper.counts()).containsEntry("x", 1).containsEntry("y", 2);
        var nested = new java.util.LinkedHashMap<String, Object>();
        nested.put("k", java.util.Arrays.asList(1, true, "s", null));
        assertThat(codec.serialize(Map.of("nested", nested))).isEqualTo("{\"nested\":{\"k\":[1,true,\"s\",null]}}");
        assertThat(codec.serialize(Map.of("n", new BigDecimal("2.5")))).isEqualTo("{\"n\":2.5}");
        assertThat(codec.serialize(Map.of("n", 2.5d))).isEqualTo("{\"n\":2.5}");
        assertThat(codec.serialize(Map.of("o", Map.of("deep", List.of(1L))))).isEqualTo("{\"o\":{\"deep\":[1]}}");
        assertThat(codec.serialize(Map.of("e", java.time.Duration.ofMillis(123)))).isEqualTo("{\"e\":123}");
        assertThat(codec.serialize(Map.of("u", java.net.URI.create("https://example.org"))))
                .isEqualTo("{\"u\":\"https://example.org\"}");
        assertThat(codec.serialize(Map.of("i", java.time.Instant.parse("2025-01-01T00:00:00Z"))))
                .isEqualTo("{\"i\":\"2025-01-01T00:00:00Z\"}");
        assertThat(codec.serialize(Map.of("r", new RoomId("!r:example.org")))).isEqualTo("{\"r\":\"!r:example.org\"}");
        assertThat(codec.serialize(Map.of("p", Presence.ONLINE))).isEqualTo("{\"p\":\"online\"}");
        assertThat(codec.serialize(Map.of("arr", new int[] { 1, 2 }))).isEqualTo("{\"arr\":[1,2]}");
        assertThat(codec.serialize(Map.of("s", "text"))).isEqualTo("{\"s\":\"text\"}");
        assertThat(codec.serialize(Map.of("b", Boolean.TRUE))).isEqualTo("{\"b\":true}");
        var withNull = new java.util.LinkedHashMap<String, Object>();
        withNull.put("z", null);
        assertThat(codec.serialize(withNull)).isEqualTo("{\"z\":null}");
    }

    @Test
    void coversParameterizedGenericRecordFallbackAndToJsonValueNodeBranches() {
        record GenericBox<T>(String text, int count) {
        }
        GenericBox<String> box = codec.deserialize("{\"text\":\"hi\",\"count\":2}", new TypeRef<GenericBox<String>>() {
        });
        assertThat(box).isEqualTo(new GenericBox<String>("hi", 2));
        record GenericNestedBox<T>(java.util.List<String> items, java.util.Map<String, Object> meta, Boolean flag,
                java.math.BigDecimal amount, Object anything) {
        }
        GenericNestedBox<String> nested = codec
                .deserialize("{\"items\":[\"a\",\"b\"],\"meta\":{\"k\":[1,true,null]},\"flag\":true,"
                        + "\"amount\":2.5,\"anything\":\"x\"}", new TypeRef<GenericNestedBox<String>>() {
                        });
        assertThat(nested.items()).containsExactly("a", "b");
        assertThat(nested.meta()).containsKey("k");
        assertThat(nested.flag()).isTrue();
        assertThat(nested.amount()).isEqualByComparingTo("2.5");
        assertThat(nested.anything()).isEqualTo("x");
        record GenericOrderBox<T>(String order) {
        }
        GenericOrderBox<String> orderBox = codec.deserialize("{\"order\":1}", new TypeRef<GenericOrderBox<String>>() {
        });
        assertThat(orderBox.order()).isNull();
        record GenericNullBox<T>(String text) {
        }
        GenericNullBox<String> nullBox = codec.deserialize("{\"text\":null}", new TypeRef<GenericNullBox<String>>() {
        });
        assertThat(nullBox.text()).isNull();
    }

    @Test
    void coversNullNodePrimitiveFallbackAndRecordFieldLookupBranches() {
        assertThat(codec.deserialize("null", Object.class)).isNull();
        assertThat(codec.deserialize("null", String.class)).isNull();
        assertThat(codec.deserialize("false", Boolean.class)).isFalse();
        assertThat(codec.deserialize("false", boolean.class)).isFalse();
        assertThat(codec.deserialize("42", int.class)).isEqualTo(42);
        assertThat(codec.deserialize("42", long.class)).isEqualTo(42L);
        assertThat(codec.deserialize("{\"displayName\":\"camel\"}", Fixture.class).displayName()).isEqualTo("camel");
        assertThat(codec.deserialize("{\"display_name\":\"snake\",\"custom\":1}", Fixture.class).displayName())
                .isEqualTo("snake");
        TypeRef<Map<String, Integer>> mapOfInt = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("[1]", mapOfInt));
        TypeRef<java.util.List<String>> listOfString = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", listOfString));
        TypeRef<java.util.Set<String>> setOfString = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", setOfString));
        TypeRef<java.util.Map<String, String>> mapOfString = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("[]", mapOfString));
        Fixture empty = codec.deserialize("{}", Fixture.class);
        assertThat(empty.displayName()).isNull();
        assertThat(empty.otherProperties()).isEmpty();
    }

    @Test
    void coversScalarRecordFallbackAndNonIdentifierRecordRejection() {
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"value\"", Fixture.class));
        assertThat(codec.deserialize("\"@alice:example.org\"", UserId.class))
                .isEqualTo(new UserId("@alice:example.org"));
    }

    @Test
    void coversToJsonValueNodeAllBranches() {
        record Wrapper(String name, int count) {
        }
        Wrapper wrapper = codec.deserialize("{\"name\":\"w\",\"count\":3}", new TypeRef<Wrapper>() {
        });
        assertThat(wrapper).isEqualTo(new Wrapper("w", 3));
        var deep = new java.util.LinkedHashMap<String, Object>();
        deep.put("str", "s");
        deep.put("bool", true);
        deep.put("num", 42);
        deep.put("nil", null);
        deep.put("list", java.util.Arrays.asList("a", 1, false));
        deep.put("map", Map.of("inner", "v"));
        assertThat(codec.serialize(deep)).isEqualTo("{\"bool\":true,\"list\":[\"a\",1,false],\"map\":{\"inner\":\"v\"},"
                + "\"nil\":null,\"num\":42,\"str\":\"s\"}");
    }

    @Test
    void coversScalarTargetsNullsAndSpecialUnions() {
        assertThat(codec.deserialize("null", PushValue.class)).isInstanceOf(PushValue.NullValue.class);
        assertThat(codec.deserialize("null", IdentityServer.BaseUrl.class))
                .isInstanceOf(IdentityServer.BaseUrl.NoIdentityServer.class);
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("null", boolean.class));
        assertThat(codec.deserialize("null", Boolean.class)).isNull();
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"true\"", Boolean.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("1", Boolean.class));
        assertThat(codec.deserialize("\"https://is.example\"", IdentityServer.BaseUrl.class))
                .isInstanceOf(IdentityServer.BaseUrl.Url.class);
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"\"", RoomAlias.class));
        assertThat(codec.deserialize("1", CallVersion.class)).isEqualTo(new CallVersion.IntegerVersion(1));
        assertThat(codec.deserialize("\"v1\"", CallVersion.class)).isEqualTo(new CallVersion.StringVersion("v1"));
        assertThat(codec.deserialize("\"text\"", PushValue.class)).isInstanceOf(PushValue.StringValue.class);
        assertThat(codec.deserialize("true", PushValue.class)).isInstanceOf(PushValue.BooleanValue.class);
        assertThat(codec.deserialize("false", PushValue.class)).isInstanceOf(PushValue.BooleanValue.class);
        assertThat(codec.deserialize("7", PushValue.class)).isInstanceOf(PushValue.IntegerValue.class);
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("{}", PushValue.class));
    }

    @Test
    void coversTemporalNumericAndArrayTargets() {
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("1704067200000", Instant.class));
        assertThat(codec.deserialize("\"2024-01-01T00:00:00Z\"", Instant.class))
                .isEqualTo(Instant.parse("2024-01-01T00:00:00Z"));
        assertThat(codec.deserialize("123", Duration.class)).isEqualTo(Duration.ofMillis(123));
        assertThat(codec.deserialize("\"PT1.5S\"", Duration.class)).isEqualTo(Duration.ofMillis(1500));
        assertThat(codec.deserialize("\"https://example.org\"", URI.class))
                .isEqualTo(URI.create("https://example.org"));
        assertThat(codec.deserialize("5", java.lang.Byte.class)).isEqualTo((byte) 5);
        assertThat(codec.deserialize("5", java.lang.Short.class)).isEqualTo((short) 5);
        assertThat(codec.deserialize("1.25", BigDecimal.class)).isEqualByComparingTo("1.25");
        assertThat(codec.deserialize("1", BigInteger.class)).isEqualTo(BigInteger.ONE);
        assertThat(codec.deserialize("1.5", Float.class)).isEqualTo(1.5f);
        assertThat(codec.deserialize("[\"a\",\"b\"]", String[].class)).containsExactly("a", "b");
    }

    @Test
    void rejectsMismatchedTargets() {
        TypeRef<List<String>> list = new TypeRef<>() {
        };
        TypeRef<Map<String, String>> map = new TypeRef<>() {
        };
        TypeRef<java.util.Set<String>> set = new TypeRef<>() {
        };
        TypeRef<java.util.Optional<String>> optional = new TypeRef<>() {
        };
        TypeRef<java.util.Queue<String>> queue = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"value\"", Fixture.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", String.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("1", URI.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"x\"", Instant.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"x\"", Duration.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"x\"", java.lang.Integer.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", list));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("[]", map));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", set));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", optional));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("\"x\"", queue));
    }

    @Test
    void coversSealedAndRecordObjectTargets() {
        record SealedHolder(PushValue value) {
        }
        SealedHolder holder = codec.deserialize("{\"value\":\"text\"}", SealedHolder.class);
        assertThat(holder.value()).isInstanceOf(PushValue.StringValue.class);
        record NestedRecord(String name, List<Integer> counts) {
        }
        NestedRecord nested = codec.deserialize("{\"name\":\"n\",\"counts\":[1,2]}", NestedRecord.class);
        assertThat(nested.counts()).containsExactly(1, 2);
        Map<String, Object> raw = codec.deserialize("{\"a\":[1,true,null]}", Map.class);
        assertThat(raw.get("a")).isInstanceOf(List.class);
    }
}
