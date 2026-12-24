package io.github.fherbreteau.matrix_client.gson;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.call.CallVersion;
import io.github.fherbreteau.matrix_client.model.push.PushValue;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.account.WhoAmIResponse;

class GsonJsonCodecTest {
    private final GsonJsonCodec codec = new GsonJsonCodec();

    private record RecordFixture(String displayName, Map<String, Object> otherProperties) {
    }

    private record ScalarFixture(String value) {
    }

    private record PrimitiveFixture(int count, long total, float ratio, boolean active) {
    }

    private record UnionFixture(IdentityServer.BaseUrl baseUrl, PushValue pushValue) {
    }

    @Test
    void deserializesModelsAndParameterizedTypes() {
        WhoAmIResponse response = codec.deserialize(
                "{\"device_id\":\"D\",\"is_guest\":false,\"user_id\":\"@a:example.org\"}", WhoAmIResponse.class);
        assertThat(response.userId()).isEqualTo(new UserId("@a:example.org"));
        assertThat(codec.deserialize("[1,2]", new TypeRef<List<Integer>>() {
        })).containsExactly(1, 2);
    }

    @Test
    void decodesPrimitiveAndNumericTypes() {
        PrimitiveFixture fixture = codec.deserialize(
                "{\"count\":3,\"total\":922337203685477580," + "\"ratio\":1.25,\"active\":true}",
                PrimitiveFixture.class);
        assertThat(fixture).isEqualTo(new PrimitiveFixture(3, 922337203685477580L, 1.25f, true));
        assertThat(codec.deserialize("5", Byte.class)).isEqualTo((byte) 5);
        assertThat(codec.deserialize("5", Short.class)).isEqualTo((short) 5);
        assertThat(codec.deserialize("1.25", BigDecimal.class)).isEqualByComparingTo("1.25");
        assertThat(codec.deserialize("1", BigInteger.class)).isEqualTo(BigInteger.ONE);
        assertThat(codec.deserialize("\"123\"", Duration.class)).isEqualTo(Duration.ofMillis(123));
        assertThat(codec.deserialize("\"PT1.5S\"", Duration.class)).isEqualTo(Duration.ofMillis(1500));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("1704067200000", Instant.class));
        assertThat(codec.deserialize("\"2024-01-01T00:00:00Z\"", Instant.class))
                .isEqualTo(Instant.parse("2024-01-01T00:00:00Z"));
        assertThat(codec.deserialize("\"https://example.org\"", URI.class))
                .isEqualTo(URI.create("https://example.org"));
    }

    @Test
    void decodesCollectionsRecordsEnumsAndSpecialUnions() {
        assertThat(codec.deserialize("{\"display_name\":\"Room\",\"custom\":true}", RecordFixture.class))
                .isEqualTo(new RecordFixture("Room", Map.of("custom", true)));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"scalar\"", ScalarFixture.class));
        assertThat(codec.deserialize("{\"base_url\":null,\"push_value\":null}", UnionFixture.class).baseUrl())
                .isInstanceOf(IdentityServer.BaseUrl.NoIdentityServer.class);
        assertThat(codec.deserialize("null", PushValue.class)).isInstanceOf(PushValue.NullValue.class);
        assertThat(codec.deserialize("\"join\"", Membership.class)).isEqualTo(Membership.JOIN);
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("1", Membership.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("true", Membership.class));
        assertThat(codec.deserialize("1", CallVersion.class)).isEqualTo(new CallVersion.IntegerVersion(1));
        assertThat(codec.deserialize("[\"a\",\"b\"]", String[].class)).containsExactly("a", "b");
        assertThat(codec.deserialize("{\"a\":[1,2]}", new TypeRef<Map<String, List<Integer>>>() {
        })).containsEntry("a", List.of(1, 2));
        assertThat(codec.deserialize("{\"a\":1}", Map.class).get("a").toString()).isEqualTo("1");
        assertThat(codec.deserialize("{\"a\":[1,true,null]}", Map.class).get("a")).isInstanceOf(List.class);
        assertThat(codec.deserialize("null", Object.class)).isNull();
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"\"", RoomAlias.class));
        assertThat(codec.deserialize("\"https://example.org\"", IdentityServer.BaseUrl.class))
                .isInstanceOf(IdentityServer.BaseUrl.Url.class);
    }

    @Test
    void handlesMalformedAndUnsupportedJsonInputs() {
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> codec.deserialize((String) null, String.class));
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> codec.deserialize("{}", (Class<String>) null));
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> codec.deserialize((byte[]) null, String.class));
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> codec.deserialize("{}", (TypeRef<String>) null));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{", Object.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("1.5", Integer.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"wrong\"", Membership.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("true", String.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("{}", new TypeRef<List<String>>() {
                }));
    }

    @Test
    void serializesModelsAndAllSupportedValueShapes() {
        assertThat(codec.serialize(new RecordFixture("München", Map.of("custom", 1))))
                .isEqualTo("{\"custom\":1,\"display_name\":\"München\"}");
        assertThat(codec.serialize(new RoomId("!r:example.org"))).isEqualTo("\"!r:example.org\"");
        assertThat(codec.serialize(new UserId("@a:example.org"))).isEqualTo("\"@a:example.org\"");
        assertThat(codec.serialize(new EventId("$e:example.org"))).isEqualTo("\"$e:example.org\"");
        assertThat(codec.serialize(new DeviceId("D"))).isEqualTo("\"D\"");
        assertThat(codec.serialize(new RoomIdOrAlias("!r:example.org"))).isEqualTo("\"!r:example.org\"");
        assertThat(codec.serialize(URI.create("https://example.org"))).isEqualTo("\"https://example.org\"");
        assertThat(codec.serialize(Instant.parse("2024-01-01T00:00:00Z"))).isEqualTo("\"2024-01-01T00:00:00Z\"");
        assertThat(codec.serialize(Duration.ofMillis(123))).isEqualTo("123");
        assertThat(codec.serialize(Membership.JOIN)).isEqualTo("\"join\"");
        assertThat(codec.serialize(new String[] { "a", "b" })).isEqualTo("[\"a\",\"b\"]");
        assertThat(codec.serialize(List.of("a", 1))).isEqualTo("[\"a\",1]");
        assertThat(codec.serialize(null)).isEqualTo("null");
        assertThat(codec.serializeToBytes("é"))
                .containsExactly("\"é\"".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertThat(codec.serializeToBytes(Map.of("n", 1), JsonSerializationMode.CANONICAL_JSON))
                .containsExactly("{\"n\":1}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    @Test
    void rejectsInvalidSerializationValuesAndModes() {
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> codec.serialize("x", null));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.serialize(new Object()));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.serialize(Map.of(1, "x")));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serialize(Map.of("n", Double.NaN)));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serialize(Map.of("n", 1.5), JsonSerializationMode.CANONICAL_JSON));
        assertThat(codec.serialize(Map.of("n", 1.5))).isEqualTo("{\"n\":1.5}");
    }

    @Test
    void serializesIdentifiersWithCoreWriterAndRegistersService() {
        assertThat(codec.serialize(Map.of("room", new RoomId("!r:example.org")), JsonSerializationMode.REQUEST))
                .isEqualTo("{\"room\":\"!r:example.org\"}");
        assertThat(ServiceLoader.load(JsonCodec.class).stream().map(ServiceLoader.Provider::get)
                .anyMatch(GsonJsonCodec.class::isInstance)).isTrue();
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
        TypeRef<java.util.Set<String>> setOfString = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", setOfString));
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
    void coversParameterizedRecordAndUnsupportedTypeRejection() {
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
        TypeRef<Map<String, Integer>> mapOfInt = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("[1]", mapOfInt));
    }

    @Test
    void coversParameterizedGenericRecordFallbackBranch() {
        record GenericBox<T>(String text, int count) {
        }
        GenericBox<String> box = codec.deserialize("{\"text\":\"hi\",\"count\":2}", new TypeRef<GenericBox<String>>() {
        });
        assertThat(box).isEqualTo(new GenericBox<String>("hi", 2));
        record GenericListBox<T>(java.util.List<String> items, java.util.Map<String, Integer> counts) {
        }
        GenericListBox<String> listBox = codec.deserialize("{\"items\":[\"a\",\"b\"],\"counts\":{\"x\":1}}",
                new TypeRef<GenericListBox<String>>() {
                });
        assertThat(listBox.items()).containsExactly("a", "b");
        assertThat(listBox.counts()).containsEntry("x", 1);
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"v\"", ScalarFixture.class));
    }

    @Test
    void coversPrimitiveTargetsCallVersionPushValueAndSealedFallbacks() {
        assertThat(codec.deserialize("42", Integer.class)).isEqualTo(42);
        assertThat(codec.deserialize("42", Long.class)).isEqualTo(42L);
        assertThat(codec.deserialize("42", BigInteger.class)).isEqualTo(BigInteger.valueOf(42));
        assertThat(codec.deserialize("1.5", Float.class)).isEqualTo(1.5f);
        assertThat(codec.deserialize("1.5", Double.class)).isEqualTo(1.5d);
        assertThat(codec.deserialize("\"1\"", CallVersion.class)).isInstanceOf(CallVersion.StringVersion.class);
        assertThat(codec.deserialize("1", CallVersion.class)).isInstanceOf(CallVersion.IntegerVersion.class);
        assertThat(codec.deserialize("\"text\"", PushValue.class)).isInstanceOf(PushValue.StringValue.class);
        assertThat(codec.deserialize("true", PushValue.class)).isInstanceOf(PushValue.BooleanValue.class);
        assertThat(codec.deserialize("7", PushValue.class)).isInstanceOf(PushValue.IntegerValue.class);
        assertThat(codec.deserialize("\"https://is.example\"", IdentityServer.BaseUrl.class))
                .isInstanceOf(IdentityServer.BaseUrl.Url.class);
        WhoAmIResponse who = codec.deserialize("{\"user_id\":\"@alice:example.org\",\"device_id\":\"DEV\"}",
                WhoAmIResponse.class);
        assertThat(who.userId()).isEqualTo(new UserId("@alice:example.org"));
        assertThat(codec.deserialize("{\"display_name\":\"Room\",\"custom\":7}", RecordFixture.class).otherProperties())
                .containsEntry("custom", codec.deserialize("7", Object.class));
    }
}
