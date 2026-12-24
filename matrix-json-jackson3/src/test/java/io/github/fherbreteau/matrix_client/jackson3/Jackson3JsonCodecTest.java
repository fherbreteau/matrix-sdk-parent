package io.github.fherbreteau.matrix_client.jackson3;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Arrays;
import java.util.ServiceLoader;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.events.call.CallVersion;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.call.CallCandidates;
import io.github.fherbreteau.matrix_client.model.events.call.SessionDescription;
import io.github.fherbreteau.matrix_client.model.events.state.room.Policy;
import io.github.fherbreteau.matrix_client.model.events.state.room.PowerLevels;
import io.github.fherbreteau.matrix_client.model.events.state.room.ServerAcl;
import io.github.fherbreteau.matrix_client.model.events.space.SpaceChild;
import io.github.fherbreteau.matrix_client.model.push.PushValue;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.receipt.SetReadMarkersRequest;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.account.WhoAmIResponse;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
import io.github.fherbreteau.matrix_client.model.events.ClientEvent;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.room.Direction;
import io.github.fherbreteau.matrix_client.model.thirdparty.Protocol;

class Jackson3Jackson3JsonCodecTest {

    private final Jackson3JsonCodec codec = new Jackson3JsonCodec();

    private record RecordFixture(String displayName, Map<String, Object> otherProperties) {
    }

    private record SimpleRecord(String value) {
    }

    private record UnionFixture(IdentityServer.BaseUrl baseUrl, PushValue value) {
    }

    @Test
    void rejectsNullArgumentsAndUnsupportedInputs() {
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> codec.deserialize((String) null, UserId.class));
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> codec.deserialize("{}", (Class<UserId>) null));
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> codec.deserialize(new byte[] { 1 }, (Class<UserId>) null));
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> codec.deserialize((byte[]) null, UserId.class));
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> codec.deserialize((byte[]) null, (TypeRef<UserId>) null));
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> codec.deserialize(new byte[] { 1 }, (TypeRef<UserId>) null));
        TypeRef<UserId> typeRef = TypeRef.of(UserId.class);
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> codec.deserialize((String) null, typeRef));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("[]", WhoAmIResponse.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec
                .deserialize("{\"device_id\":\"x\",\"is_guest\":false,\"user_id\":\"invalid\"}", WhoAmIResponse.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{", typeRef));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec
                .deserialize("{\"device_id\":\"x\",\"is_guest\":false,\"user_id\":\"bad\"}", WhoAmIResponse.class));
        StringBuilder builder = new StringBuilder("unsupported");
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.serialize(builder));
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> codec.serializeToBytes("value", null));
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> codec.serialize("value", null));
        Object object = new Object();
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.serializeToBytes(object));
        Map<String, Object> map = Map.of("n", Double.NaN);
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serializeToBytes(map, JsonSerializationMode.REQUEST));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serialize(object, JsonSerializationMode.CANONICAL_JSON));
    }

    @Test
    void deserializesRecordsWithSnakeCaseAndIdentifiers() {
        WhoAmIResponse response = codec.deserialize(
                "{\"device_id\":\"DEVICE\",\"is_guest\":false,\"user_id\":\"@alice:example.org\"}",
                WhoAmIResponse.class);

        assertThat(response.deviceId().value()).isEqualTo("DEVICE");
        assertThat(response.isGuest()).isFalse();
        assertThat(response.userId()).isEqualTo(new UserId("@alice:example.org"));
    }

    @Test
    void decodesParameterizedListsAndMaps() {
        List<Protocol> protocols = codec.deserialize(
                "[{\"user_fields\":[\"nick\"],\"location_fields\":[],"
                        + "\"icon\":\"https://example.org/icon\",\"field_types\":{},\"instances\":[]}]",
                new TypeRef<List<Protocol>>() {
                });
        Map<String, Protocol> byName = codec.deserialize("{\"irc\":{\"user_fields\":[\"nick\"],"
                + "\"location_fields\":[],\"icon\":\"https://example.org/icon\",\"field_types\":{},"
                + "\"instances\":[]}}", new TypeRef<Map<String, Protocol>>() {
                });

        assertThat(protocols).hasSize(1).first().extracting(Protocol::userFields).isEqualTo(List.of("nick"));
        assertThat(byName).containsKey("irc").extractingByKey("irc").isInstanceOf(Protocol.class);
    }

    @Test
    void preservesOrderedNestedMapsForEventContent() {
        String json = "{\"content\":{\"z\":1,\"a\":{\"second\":true,\"first\":null}},"
                + "\"event_id\":\"$event:example.org\",\"origin_server_ts\":\"2024-01-01T00:00:00Z\","
                + "\"room_id\":\"!room:example.org\",\"sender\":\"@alice:example.org\",\"type\":\"x.test\"}";
        Map<String, Object> content = codec.deserialize(json, ClientEvent.class).content();

        assertThat(content.keySet().stream().toList()).containsExactly("z", "a");
        Map<?, ?> nested = (Map<?, ?>) content.get("a");
        assertThat(nested.keySet().stream().map(Object::toString).toList()).containsExactly("second", "first");
        assertThat(content.get("z")).isInstanceOf(Number.class);
    }

    @Test
    void capturesUnknownPropertiesAndFlattensThemOnSerialization() {
        ServerDiscoveryInformation discovery = codec.deserialize(
                "{\"m.homeserver\":{\"base_url\":\"https://hs.example\"}," + "\"custom\":{\"enabled\":true}}",
                ServerDiscoveryInformation.class);

        assertThat(discovery.other()).containsEntry("custom", Map.of("enabled", true));
        assertThat(codec.serialize(discovery)).contains("\"custom\":{\"enabled\":true}").doesNotContain("\"other\"");
    }

    @Test
    void rejectsDuplicateKeysAndWrapsCodecSerializationAndDeserializationErrors() {
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("{\"a\":1,\"a\":2}", Map.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.serialize(UUID.randomUUID()));
    }

    @Test
    void materializesEveryNeutralJsonTreeShape() {
        Map<String, Object> tree = codec.deserialize(
                "{\"object\":{\"string\":\"value\",\"boolean\":true,\"integer\":1,\"decimal\":1.5,\"null\":null},"
                        + "\"array\":[\"item\",false,2,2.5,null]}",
                new TypeRef<Map<String, Object>>() {
                });

        Map<?, ?> object = (Map<?, ?>) tree.get("object");
        assertThat(object.get("string")).isEqualTo("value");
        assertThat(object.get("boolean")).isEqualTo(true);
        assertThat(object.get("integer")).isEqualTo(1);
        assertThat(object.get("decimal")).isEqualTo(new BigDecimal("1.5"));
        assertThat(object.containsKey("null")).isTrue();
        assertThat(object.get("null")).isNull();
        List<?> array = (List<?>) tree.get("array");
        assertThat(array).hasSize(5);
        assertThat(array.get(0)).isEqualTo("item");
        assertThat(array.get(1)).isEqualTo(false);
        assertThat(array.get(2)).isEqualTo(2);
        assertThat(array.get(3)).isEqualTo(new BigDecimal("2.5"));
        assertThat(array.get(4)).isNull();
    }

    @Test
    void serializesIdentifiersAndCanonicalObjects() {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("b", new RoomId("!room:example.org"));
        value.put("a", "é");

        assertThat(codec.serialize(value)).isEqualTo("{\"a\":\"é\",\"b\":\"!room:example.org\"}");
    }

    @Test
    void serializesAndDeserializesUtf8BytesWithoutStringConversion() {
        byte[] json = "{\"display_name\":\"München\"}".getBytes(StandardCharsets.UTF_8);

        assertThat(codec.deserialize(json, RecordFixture.class)).isEqualTo(new RecordFixture("München", Map.of()));
        assertThat(codec.deserialize(json, TypeRef.of(RecordFixture.class)))
                .isEqualTo(new RecordFixture("München", Map.of()));
        assertThat(codec.serializeToBytes(new RecordFixture("München", Map.of())))
                .containsExactly("{\"display_name\":\"München\"}".getBytes(StandardCharsets.UTF_8));
        assertThat(codec.serializeToBytes(Map.of("fraction", 1), JsonSerializationMode.CANONICAL_JSON))
                .containsExactly("{\"fraction\":1}".getBytes(StandardCharsets.UTF_8));
        Map<String, Object> data = Map.of("fraction", 1.5);
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serializeToBytes(data, JsonSerializationMode.CANONICAL_JSON));
    }

    @Test
    void serializesSupportedMatrixJavaTimeValues() {
        assertThat(codec.serialize(URI.create("https://example.org"))).isEqualTo("\"https://example.org\"");
        assertThat(codec.serialize(Instant.parse("2024-01-01T00:00:00Z"))).isEqualTo("\"2024-01-01T00:00:00Z\"");
        assertThat(codec.serialize(Duration.ofMillis(123))).isEqualTo("123");
    }

    @Test
    void coversNumericConversionsAndDurationFallback() {
        assertThat(codec.deserialize("5", Byte.class)).isEqualTo((byte) 5);
        assertThat(codec.deserialize("5", Short.class)).isEqualTo((short) 5);
        assertThat(codec.deserialize("1.25", BigDecimal.class)).isEqualByComparingTo("1.25");
        assertThat(codec.deserialize("1", BigInteger.class)).isEqualTo(BigInteger.ONE);
        assertThat(codec.deserialize("0.25", Float.class)).isEqualTo(0.25f);
        assertThat(codec.deserialize("\"123\"", Duration.class)).isEqualTo(Duration.ofMillis(123));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("1.5", Integer.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("true", URI.class));
    }

    @Test
    void rejectsMalformedJsonAndNonFiniteNumbers() {
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("{", WhoAmIResponse.class));
        assertThat(codec.serialize(Map.of("fraction", 1.5))).isEqualTo("{\"fraction\":1.5}");
        Map<String, Object> data = Map.of("non_finite", Double.NaN);
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.serialize(data));
    }

    @Test
    void retainsUnknownEventContentAsRawData() {
        UnknownEventContent unknown = codec.deserialize("{\"type\":\"x.unknown\",\"content\":{\"n\":1}}",
                UnknownEventContent.class);

        assertThat(unknown.type()).isEqualTo("x.unknown");
        assertThat(unknown.content()).containsEntry("n", 1);
    }

    @Test
    void serializesRecordPropertiesAndFlattensAdditionalProperties() {
        RecordFixture fixture = new RecordFixture("A room", Map.of("custom", true));

        assertThat(codec.serialize(fixture)).isEqualTo("{\"custom\":true,\"display_name\":\"A room\"}");
        assertThat(codec.deserialize("{\"display_name\":\"A room\",\"custom\":true}", RecordFixture.class))
                .isEqualTo(fixture);
    }

    @Test
    void decodesNumericInstantAndIsoOrNumericDuration() {
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("1704067200000", Instant.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("1.5", Instant.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("1.5", Duration.class));
        assertThat(codec.deserialize("123", Duration.class)).isEqualTo(Duration.ofMillis(123));
        assertThat(codec.deserialize("\"PT1.5S\"", Duration.class)).isEqualTo(Duration.ofMillis(1500));
    }

    @Test
    void rejectsUnsupportedGenericTypeShapesAndDuplicateKeys() {
        TypeRef<List<String>> listTypeRef = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", listTypeRef));
        TypeRef<Map<String, Integer>> mapTypeRef = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("{\"a\":1,\"a\":2}", mapTypeRef));
    }

    @SuppressWarnings("unchecked")
    @Test
    void convertsNestedArraysAndParameterizedCollections() {
        String[][] values = codec.deserialize("[[\"a\"],[\"b\"]]", String[][].class);
        assertThat(Arrays.deepEquals(values, new String[][] { { "a" }, { "b" } })).isTrue();
        assertThat(codec.deserialize("[1,2]", new TypeRef<List<Integer>>() {
        })).containsExactly(1, 2);
        TypeRef<List<Integer>> type = new TypeRef<>() {
        };
        assertThat(codec.deserialize("[null]", type)).containsExactly((Integer) null);
        assertThat(codec.deserialize("{\"one\":2}", new TypeRef<Map<String, Integer>>() {
        })).containsEntry("one", 2);
        Map<String, Object> nested = codec.deserialize("{\"nested\":[1,true,null]}", Map.class);
        assertThat(nested.get("nested")).isInstanceOf(List.class);
        assertThat(codec.deserialize("{\"unexpected\":true}", SimpleRecord.class).value()).isNull();
    }

    @Test
    void supportsClassTokensAndJsonNull() {
        TypeRef<SimpleRecord> simpleRecord = TypeRef.of(SimpleRecord.class);
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"value\"", simpleRecord));
        assertThat(codec.deserialize("null", new TypeRef<List<String>>() {
        })).isNull();
        assertThat(codec.deserialize("null", new TypeRef<Map<String, String>>() {
        })).isNull();
        assertThat(codec.deserialize("null", new TypeRef<java.util.Set<String>>() {
        })).isNull();
        TypeRef<Map<String, Integer>> mapOfInt = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("[1]", mapOfInt));
        UnionFixture unions = codec.deserialize("{\"base_url\":null,\"value\":null}", UnionFixture.class);
        assertThat(unions.baseUrl()).isInstanceOf(IdentityServer.BaseUrl.NoIdentityServer.class);
        assertThat(unions.value()).isInstanceOf(PushValue.NullValue.class);
    }

    @Test
    void mapsSpecialWireNamesAndOptionalDiscoveryIdentityServer() {
        assertThat(codec.deserialize("{\"m.homeserver\":{\"base_url\":\"https://hs.example\"}}",
                ServerDiscoveryInformation.class).identityServer()).isNull();
        assertThat(codec.deserialize("{\"m.homeserver\":{\"base_url\":\"https://hs.example\"}}",
                ServerDiscoveryInformation.class).other()).doesNotContainKey("m.homeserver");
        ServerDiscoveryInformation result = codec.deserialize(
                "{\"m.homeserver\":{\"base_url\":\"https://hs.example\"},"
                        + "\"m.identity_server\":{\"base_url\":\"https://is.example\"}}",
                ServerDiscoveryInformation.class);

        assertThat(result.homeServer().baseUrl()).isEqualTo(URI.create("https://hs.example"));
        assertThat(result.identityServer().baseUrl()).isEqualTo(URI.create("https://is.example"));
    }

    @Test
    void supportsModelSpecificWirePropertyNames() {
        SetReadMarkersRequest request = new SetReadMarkersRequest(new EventId("$f"), null, null);

        assertThat(codec.serialize(request))
                .isEqualTo("{\"m.fully_read\":\"$f\",\"m.read\":null,\"m.read.private\":null}");
        assertThat(codec.deserialize("{\"m.fully_read\":\"$f\"}", SetReadMarkersRequest.class))
                .isEqualTo(new SetReadMarkersRequest(new EventId("$f"), null, null));
    }

    @Test
    void serializesEnumsArraysNullsAndStringEscapes() {
        assertThat(codec.serialize(Membership.JOIN)).isEqualTo("\"join\"");
        assertThat(codec.serialize(Direction.FORWARD)).isEqualTo("\"f\"");
        assertThat(codec.deserialize("\"join\"", Membership.class)).isEqualTo(Membership.JOIN);
        assertThat(codec.deserialize("\"f\"", Direction.class)).isEqualTo(Direction.FORWARD);
        assertThat(codec.serialize(new String[] { "a", "b" })).isEqualTo("[\"a\",\"b\"]");
        assertThat(codec.serialize(null)).isEqualTo("null");
        assertThat(codec.serialize("a\\n\"b")).isEqualTo("\"a\\\\n\\\"b\"");
    }

    @Test
    void handlesExtraPropertyCollisionsAndRejectsNonStringJsonKeys() {
        RecordFixture collision = new RecordFixture("room", Map.of("display_name", "other"));
        assertThat(codec.serialize(collision)).isEqualTo("{\"display_name\":\"other\"}");
        Map<Object, Object> notStringKey = Map.of(1, "not a string key");
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.serialize(notStringKey));
    }

    @Test
    void serializesNumberShapesAndRejectsOutOfRangeValues() {
        assertThat(codec.serialize(Map.of("n", Integer.valueOf(5)))).isEqualTo("{\"n\":5}");
        assertThat(codec.serialize(Map.of("n", Long.valueOf(-5)))).isEqualTo("{\"n\":-5}");
        assertThat(codec.serialize(Map.of("n", new BigDecimal("5.0")))).isEqualTo("{\"n\":5}");
        assertThat(codec.serialize(Map.of("n", new BigDecimal("1.25")))).isEqualTo("{\"n\":1.25}");
        Map<String, Object> bigIntMap = Map.of("n", BigInteger.valueOf(9007199254740992L));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serialize(bigIntMap, JsonSerializationMode.CANONICAL_JSON));
        Map<String, Object> bigNanMap = Map.of("n", Double.NaN);
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.serialize(bigNanMap));
    }

    @Test
    void appliesStrictModeOnlyWhenRequested() {
        Map<String, Object> payload = Map.of("fraction", 1.5);
        assertThat(codec.serialize(payload)).isEqualTo("{\"fraction\":1.5}");
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.serialize(payload, JsonSerializationMode.CANONICAL_JSON));
        assertThat(codec.serialize(Map.of("integer", 1), JsonSerializationMode.CANONICAL_JSON))
                .isEqualTo("{\"integer\":1}");
    }

    @Test
    void rejectsInvalidIdentifiersAndEnumValues() {
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"invalid\"", UserId.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"unknown\"", Membership.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("1", Membership.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("true", String.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"not a uri\"", URI.class));
    }

    @Test
    void decodesNestedRecordsTypedExtrasAndCamelCaseWireNames() {
        CallCandidates candidates = codec.deserialize(
                "{\"call_id\":\"c\",\"candidates\":[{\"candidate\":\"candidate\","
                        + "\"sdpMLineIndex\":2,\"sdpMid\":\"audio\"}],\"party_id\":\"p\",\"version\":\"1\"}",
                CallCandidates.class);

        assertThat(candidates.candidates()).containsExactly(new CallCandidates.Candidate("candidate", 2, "audio"));
        assertThat(codec.deserialize("{\"ed25519\":\"key\",\"key_id\":\"value\"}", Policy.PublicKeys.class)
                .otherProperties()).containsEntry("key_id", "value");
        assertThat(codec.deserialize("{\"room\":4,\"custom\":5}", PowerLevels.Notifications.class).otherProperties())
                .containsEntry("custom", 5);
    }

    @Test
    void handlesExplicitNullUnionValuesAndToleratedFields() {
        IdentityServer identityServer = codec.deserialize("{\"base_url\":null}", IdentityServer.class);
        assertThat(identityServer.baseUrl()).isInstanceOf(IdentityServer.BaseUrl.NoIdentityServer.class);
        assertThat(codec.deserialize("null", PushValue.class)).isInstanceOf(PushValue.NullValue.class);
        assertThat(codec.deserialize("{\"allow_ip_literals\":\"invalid\"}", ServerAcl.class).allowIpLiterals())
                .isTrue();
        assertThat(codec.deserialize("{\"order\":12}", SpaceChild.class).order()).isNull();
        assertThat(codec.deserialize("{\"sdp\":\"v=0\",\"type\":\"offer\"}", SessionDescription.class))
                .isEqualTo(new SessionDescription("v=0", "offer"));
    }

    @Test
    void coversRemainingClassAndParameterizedConversionBranches() {
        assertThat(codec.deserialize("\"!room:example.org\"", RoomId.class)).isEqualTo(new RoomId("!room:example.org"));
        assertThat(codec.deserialize("{\"value\":\"value\"}", SimpleRecord.class)).isEqualTo(new SimpleRecord("value"));
        assertThat(codec.deserialize("[1,2]", Object.class)).isEqualTo(List.of(1, 2));
        assertThat(codec.deserialize("1.5", Object.class)).isInstanceOf(Number.class);
        assertThat(codec.deserialize("\"value\"", Object.class)).isEqualTo("value");
        assertThat(codec.deserialize("{}", new TypeRef<Map<String, Object>>() {
        })).isEmpty();
        assertThat(codec.deserialize("{\"one\":\"value\"}", new TypeRef<Map<String, String>>() {
        })).containsEntry("one", "value");
        assertThat(codec.deserialize("true", Object.class)).isEqualTo(true);
        assertThat(codec.deserialize("[1,2]", Integer[].class)).containsExactly(1, 2);
        assertThat(codec.deserialize("[\"first\",\"second\"]", String[].class)).containsExactly("first", "second");
        assertThat(codec.deserialize("{\"one\":1}", new TypeRef<Map<String, Integer>>() {
        })).containsEntry("one", 1);
        assertThat(codec.deserialize("[1,2]", new TypeRef<List<Integer>>() {
        })).containsExactly(1, 2);
        assertThat(codec.deserialize("{\"one\":1}", new TypeRef<Map<String, Integer>>() {
        })).containsEntry("one", 1);
        assertThat(codec.deserialize("\"v1\"", CallVersion.class)).isEqualTo(new CallVersion.StringVersion("v1"));
        assertThat(codec.deserialize("2", CallVersion.class)).isEqualTo(new CallVersion.IntegerVersion(2));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("true", CallVersion.class));
        assertThat(codec.deserialize("\"text\"", PushValue.class)).isEqualTo(new PushValue.StringValue("text"));
        assertThat(codec.deserialize("true", PushValue.class)).isEqualTo(new PushValue.BooleanValue(true));
        assertThat(codec.deserialize("1", PushValue.class)).isEqualTo(new PushValue.IntegerValue(1));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("1.5", PushValue.class));
        String wrongTypeForBaseUrl = "1";
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize(wrongTypeForBaseUrl, IdentityServer.BaseUrl.class));
        TypeRef<List<String>> listOfStrings = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("[1]", listOfStrings));
    }

    @Test
    void coversMoreRecordAndSerializationShapes() {
        RecordFixture fixture = new RecordFixture("name", Map.of("extra", Map.of("nested", List.of(1, 2))));
        assertThat(codec.serialize(List.of(fixture, new SimpleRecord("scalar"))))
                .isEqualTo("[{\"display_name\":\"name\",\"extra\":{\"nested\":[1,2]}},{\"value\":\"scalar\"}]");
        assertThat(codec.deserialize("{\"display_name\":\"name\",\"extra\":{\"nested\":[1,2]}}", RecordFixture.class))
                .isEqualTo(fixture);
        assertThat(codec.serialize(Map.of("unicode", "München", "instant", Instant.parse("2024-01-01T00:00:00Z"))))
                .isEqualTo("{\"instant\":\"2024-01-01T00:00:00Z\",\"unicode\":\"München\"}");
        assertThat(codec.serialize(new int[] { 1, 2, 3 })).isEqualTo("[1,2,3]");
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("{\"alias\":\"\"}", RoomAlias.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"not-an-enum\"", Membership.class));
    }

    @Test
    void registersAsAJsonCodecProvider() {
        assertThat(ServiceLoader.load(JsonCodec.class).stream().map(ServiceLoader.Provider::get)
                .anyMatch(Jackson3JsonCodec.class::isInstance)).isTrue();
    }

    @Test
    void coversNonIdentifierScalarRecordFallbackBranch() {
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"plain\"", SimpleRecord.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"plain\"", RecordFixture.class));
        assertThat(codec.deserialize("\"@alice:example.org\"", UserId.class))
                .isEqualTo(new UserId("@alice:example.org"));
    }

    @Test
    void rejectsAnEmptyDocument() {
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("", Object.class));
    }
}
