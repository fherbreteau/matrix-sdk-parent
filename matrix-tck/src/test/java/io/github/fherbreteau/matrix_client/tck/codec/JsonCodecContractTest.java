package io.github.fherbreteau.matrix_client.tck.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.util.Set;
import java.util.Arrays;
import io.github.fherbreteau.matrix_client.core.internal.model.AuthBody;
import io.github.fherbreteau.matrix_client.model.account.RegisterRequest;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.push.SetPusherRequest;
import io.github.fherbreteau.matrix_client.model.push.PushAction;
import io.github.fherbreteau.matrix_client.model.push.PushRule;
import io.github.fherbreteau.matrix_client.model.events.call.CallReject;
import io.github.fherbreteau.matrix_client.model.events.call.CallVersion;
import io.github.fherbreteau.matrix_client.model.room.CreateRoomRequest;
import java.util.HashMap;
import java.time.Instant;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.push.PushValue;
import io.github.fherbreteau.matrix_client.model.push.PushCondition;
import io.github.fherbreteau.matrix_client.model.message.TimestampToEventResponse;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.e2ee.CrossSigningKey;
import io.github.fherbreteau.matrix_client.model.e2ee.CrossSigningKeyUsage;
import io.github.fherbreteau.matrix_client.model.e2ee.SignatureUploadFailure;
import io.github.fherbreteau.matrix_client.model.e2ee.Signed;
import io.github.fherbreteau.matrix_client.model.events.e2ee.RoomKeyRequest;
import io.github.fherbreteau.matrix_client.model.events.e2ee.RequestAction;
import io.github.fherbreteau.matrix_client.core.internal.model.SignaturesUploadResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.ToDeviceRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.DeviceKeys;
import io.github.fherbreteau.matrix_client.model.e2ee.Key;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyAlgorithm;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyId;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysClaimResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysQueryResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysUploadRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.SignedKey;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.account.RequestTokenResponse;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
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
    void genericTargetsUseCompleteTypeInformation() {
        Map<String, List<Integer>> value = codec().deserialize("{\"values\":[1,2]}",
                new TypeRef<Map<String, List<Integer>>>() {
                });

        assertThat(value).containsOnlyKeys("values");
        assertThat(value.get("values")).containsExactly(1, 2);
    }

    @Test
    void legacyClassOnlyProviderKeepsClassDecodingAndRejectsParameterizedTargets() {
        JsonCodec legacyCodec = new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return type.cast("decoded");
            }

            @Override
            public <T> String serialize(T value) {
                return String.valueOf(value);
            }
        };

        assertThat(legacyCodec.deserialize("ignored", String.class)).isEqualTo("decoded");
        TypeRef<List<Integer>> listRef = new TypeRef<List<Integer>>() {
        };
        assertThatExceptionOfType(UnsupportedOperationException.class)
                .isThrownBy(() -> legacyCodec.deserialize("[]", listRef))
                .withMessage("This JsonCodec does not support parameterized target types");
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

        assertThat(json).isEqualTo("{\"sid\":\"session\"}");
        assertThat(codec().deserialize(json, RequestTokenResponse.class)).isEqualTo(response);
    }

    @Test
    void omitsUnsetComponentsOfRequestBodies() {
        RegisterRequest register = new RegisterRequest(null, null, true, null, null, null,
                "m.login.application_service", "alice");
        CreateRoomRequest createRoom = new CreateRoomRequest(null, null, null, null, null, "room", null, null, null,
                null, null, null);

        assertThat(codec().serialize(register))
                .isEqualTo("{\"inhibit_login\":true,\"type\":\"m.login.application_service\",\"username\":\"alice\"}");
        assertThat(codec().serialize(createRoom, JsonSerializationMode.CANONICAL_JSON))
                .isEqualTo("{\"name\":\"room\"}");
        assertThat(codec().serialize(new AuthBody(new AuthenticationData("m.login.dummy", null, null))))
                .isEqualTo("{\"auth\":{\"type\":\"m.login.dummy\"}}");
    }

    @Test
    void writesTheNullKindThatDeletesAPusher() {
        SetPusherRequest request = new SetPusherRequest("key", null, "app", null, null, null, null, null, null);

        assertThat(codec().serialize(request)).isEqualTo("{\"app_id\":\"app\",\"kind\":null,\"pushkey\":\"key\"}");
    }

    @Test
    void writesExplicitNullValuesAsNull() {
        IdentityServer none = new IdentityServer(new IdentityServer.BaseUrl.NoIdentityServer(), null);
        PushCondition condition = new PushCondition("event_property_is", "content.key", null, null,
                new PushValue.NullValue());

        assertThat(codec().serialize(none)).isEqualTo("{\"base_url\":null}");
        assertThat(codec().serialize(new IdentityServer(null, null))).isEqualTo("{}");
        assertThat(codec().serialize(condition))
                .isEqualTo("{\"key\":\"content.key\",\"kind\":\"event_property_is\",\"value\":null}");
    }

    @Test
    void keepsNullMapEntriesListElementsAndApplicationComponents() {
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("entry", null);
        content.put("list", Arrays.asList(1, null));

        assertThat(codec().serialize(new AuthenticationData(null, null, content)))
                .isEqualTo("{\"entry\":null,\"list\":[1,null]}");
        assertThat(codec().serialize(new ApplicationRecord(null))).isEqualTo("{\"some_value\":null}");
    }

    private record ApplicationRecord(String someValue) {
    }

    @Test
    void roundTripsScalarUnionsAsScalars() {
        assertRoundTrip(new PushValue.StringValue("d"), PushValue.class, "\"d\"");
        assertRoundTrip(new PushValue.IntegerValue(7), PushValue.class, "7");
        assertRoundTrip(new PushValue.BooleanValue(false), PushValue.class, "false");
        assertRoundTrip(CallVersion.V1, CallVersion.class, "\"1\"");
        assertRoundTrip(CallVersion.V0, CallVersion.class, "0");
        assertRoundTrip(new CallReject("call", "party", CallVersion.V1, Map.of()), CallReject.class,
                "{\"call_id\":\"call\",\"party_id\":\"party\",\"version\":\"1\"}");
        assertRoundTrip(new IdentityServer.BaseUrl.Url(URI.create("https://id.example.org")),
                IdentityServer.BaseUrl.class, "\"https://id.example.org\"");
        assertRoundTrip(new PushCondition("event_property_is", "k", null, null, new PushValue.IntegerValue(2)),
                PushCondition.class, "{\"key\":\"k\",\"kind\":\"event_property_is\",\"value\":2}");
        assertRoundTrip(
                new IdentityServer(new IdentityServer.BaseUrl.Url(URI.create("https://id.example.org")), Map.of()),
                IdentityServer.class, "{\"base_url\":\"https://id.example.org\"}");
    }

    @Test
    void roundTripsPushActions() {
        List<PushAction> actions = List.of(new PushAction.Notify(),
                new PushAction.SetTweak("sound", new PushValue.StringValue("default")),
                new PushAction.SetTweak("highlight", new PushValue.BooleanValue(false)),
                new PushAction.SetTweak("highlight", null),
                new PushAction.SetTweak("custom", new PushValue.NullValue()));
        String json = "[\"notify\",{\"set_tweak\":\"sound\",\"value\":\"default\"},"
                + "{\"set_tweak\":\"highlight\",\"value\":false},{\"set_tweak\":\"highlight\"},"
                + "{\"set_tweak\":\"custom\",\"value\":null}]";

        assertThat(codec().serialize(actions)).isEqualTo(json);
        assertThat(codec().deserialize(json, new TypeRef<List<PushAction>>() {
        })).isEqualTo(actions);
        assertRoundTrip(new PushRule(actions, true, true, ".m.rule.x", List.of(), null), PushRule.class, null);
        assertRoundTrip(new PushAction.Notify(), PushAction.class, "\"notify\"");
    }

    @Test
    void ignoresHistoricalPushActions() {
        PushRule rule = codec().deserialize("{\"actions\":[\"dont_notify\",\"coalesce\"],\"default\":false,"
                + "\"enabled\":true,\"rule_id\":\"r\"}", PushRule.class);

        assertThat(rule.actions()).isEmpty();
        assertThat(codec().deserialize("[\"coalesce\",\"notify\"]", new TypeRef<List<PushAction>>() {
        })).containsExactly(new PushAction.Notify());
    }

    @Test
    void rejectsUnrecognisedPushActions() {
        JsonCodec codec = codec();
        for (String json : List.of("\"other\"", "\"dont_notify\"", "{\"value\":true}", "{\"set_tweak\":1}", "1")) {
            assertThatExceptionOfType(CodecMatrixException.class)
                    .isThrownBy(() -> codec.deserialize(json, PushAction.class));
        }
    }

    private <T> void assertRoundTrip(T value, Class<T> type, String json) {
        String written = codec().serialize(value);
        if (json != null) {
            assertThat(written).isEqualTo(json);
        }
        assertThat(codec().deserialize(written, type)).isEqualTo(value);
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

    @Test
    void serializesIdentifierRecordsAsJsonScalars() {
        JsonCodec codec = codec();
        assertThat(codec.serialize(new UserId("@alice:example.org"))).isEqualTo("\"@alice:example.org\"");
        assertThat(codec.serialize(Map.of("user", new UserId("@alice:example.org"))))
                .isEqualTo("{\"user\":\"@alice:example.org\"}");
    }

    @Test
    void mapsExceptionalWireNamesAndCapturesOnlyUnmatchedKeysAsExtras() {
        JsonCodec codec = codec();
        ServerDiscoveryInformation discovery = codec.deserialize(
                "{\"m.homeserver\":{\"base_url\":\"https://hs.example.org\"},\"m.identity_server\":{\"base_url\":\"https://is.example.org\"},\"custom\":42}",
                ServerDiscoveryInformation.class);

        assertThat(discovery.homeServer().baseUrl()).isEqualTo(URI.create("https://hs.example.org"));
        assertThat(discovery.identityServer().baseUrl()).isEqualTo(URI.create("https://is.example.org"));
        assertThat(discovery.other()).hasSize(1);
        assertThat(discovery.other().get("custom")).isInstanceOfSatisfying(Number.class,
                number -> assertThat(number.intValue()).isEqualTo(42));

        String json = codec.serialize(discovery);
        assertThat(json).contains("\"m.homeserver\":{\"base_url\":\"https://hs.example.org\"}")
                .contains("\"m.identity_server\":{\"base_url\":\"https://is.example.org\"}").contains("\"custom\":42");
        assertThat(codec.deserialize(json, ServerDiscoveryInformation.class)).isEqualTo(discovery);
    }

    @Test
    void decodesNestedParameterizedRecordsWithCorrectElementClasses() {
        JsonCodec codec = codec();
        Map<String, List<UserId>> decoded = codec.deserialize("{\"users\":[\"@a:example.org\",\"@b:example.org\"]}",
                new TypeRef<Map<String, List<UserId>>>() {
                });

        assertThat(decoded).containsEntry("users", List.of(new UserId("@a:example.org"), new UserId("@b:example.org")));
        assertThat(decoded.get("users").getFirst()).isInstanceOf(UserId.class);
    }

    @Test
    void decodesGenericRecordsWithTheirTypeArguments() {
        JsonCodec codec = codec();

        GenericBox<Integer> simple = codec.deserialize("{\"value\":1,\"items\":[2],\"named\":{\"a\":3}}",
                new TypeRef<GenericBox<Integer>>() {
                });
        assertThat(simple).isEqualTo(new GenericBox<>(1, List.of(2), Map.of("a", 3)));

        GenericBox<GenericBox<UserId>> nested = codec.deserialize("{\"value\":{\"value\":\"@a:example.org\"}}",
                new TypeRef<GenericBox<GenericBox<UserId>>>() {
                });
        assertThat(nested.value().value()).isEqualTo(new UserId("@a:example.org"));

        GenericHolder holder = codec.deserialize("{\"box\":{\"value\":true}}", GenericHolder.class);
        assertThat(holder.box().value()).isTrue();
    }

    @Test
    void rejectsValuesWhichDoNotMatchTheTypeArgumentsOfGenericRecords() {
        JsonCodec codec = codec();
        TypeRef<GenericBox<Integer>> type = new TypeRef<>() {
        };

        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("{\"value\":\"x\"}", type));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("{\"items\":[\"x\"]}", type));
    }

    @Test
    void boxedBooleanAcceptsJsonNullAndTrueFalseButRejectsOtherKinds() {
        JsonCodec codec = codec();
        assertThat(codec.deserialize("null", Boolean.class)).isNull();
        assertThat(codec.deserialize("true", Boolean.class)).isTrue();
        assertThat(codec.deserialize("false", Boolean.class)).isFalse();
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"true\"", Boolean.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("1", Boolean.class));
    }

    @Test
    void primitiveBooleanRejectsJsonNullAndNonBooleanKinds() {
        JsonCodec codec = codec();
        assertThat(codec.deserialize("true", boolean.class)).isTrue();
        assertThat(codec.deserialize("false", boolean.class)).isFalse();
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("null", boolean.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"true\"", boolean.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("1", boolean.class));
    }

    @Test
    void rejectsEnumValuesThatDifferOnlyByCaseFromTheWireToken() {
        JsonCodec codec = codec();
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"KNOCK\"", Membership.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"F\"", Direction.class));
        assertThat(codec.deserialize("\"knock\"", Membership.class)).isEqualTo(Membership.KNOCK);
    }

    @Test
    void preservesJsonNullElementsInDecodedCollections() {
        JsonCodec codec = codec();
        List<Object> values = codec.deserialize("[1,null,\"x\"]", new TypeRef<List<Object>>() {
        });

        assertThat(values).hasSize(3);
        assertThat(values.get(0)).isInstanceOfSatisfying(Number.class,
                number -> assertThat(number.intValue()).isEqualTo(1));
        assertThat(values.get(1)).isNull();
        assertThat(values.get(2)).isEqualTo("x");
    }

    @Test
    void decodedRawJsonTreesAreRecursivelyImmutableAndOrdered() {
        JsonCodec codec = codec();
        Map<String, Object> decoded = codec.deserialize("{\"z\":1,\"a\":null,\"m\":{\"y\":2},\"l\":[1,null]}",
                new TypeRef<Map<String, Object>>() {
                });

        assertThat(decoded.keySet()).containsExactly("z", "a", "m", "l");
        assertThat(decoded).containsEntry("a", null);
        UnsupportedOperationException topPut = catchThrowableOfType(UnsupportedOperationException.class,
                () -> decoded.put("new", 1));
        assertThat(topPut).isNotNull();
        @SuppressWarnings("unchecked")
        Map<String, Object> nested = (Map<String, Object>) decoded.get("m");
        assertThat(nested.keySet()).containsExactly("y");
        assertThat(catchThrowableOfType(UnsupportedOperationException.class, () -> nested.put("new", 1))).isNotNull();
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) decoded.get("l");
        assertThat(list).hasSize(2);
        assertThat(list.get(0)).isInstanceOfSatisfying(Number.class,
                number -> assertThat(number.intValue()).isEqualTo(1));
        assertThat(list.get(1)).isNull();
        assertThat(catchThrowableOfType(UnsupportedOperationException.class, () -> list.add(2))).isNotNull();
    }

    @Test
    void rejectsFractionalAndOversizedNumbersInRecordFields() {
        JsonCodec codec = codec();
        String condition = "{\"kind\":\"event_property_is\",\"key\":\"k\",\"value\":";
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize(condition + "1.5}", PushCondition.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize(condition + "18446744073709551617}", PushCondition.class));
        assertThat(codec.deserialize(condition + "2.0}", PushCondition.class).value())
                .isEqualTo(new PushValue.IntegerValue(2));
    }

    @Test
    @Timeout(2)
    void rejectsHugeExponentsWithoutExpandingThem() {
        JsonCodec codec = codec();
        for (String number : List.of("1e50000000", "-1e50000000", "1e-50000000")) {
            assertThatExceptionOfType(CodecMatrixException.class)
                    .isThrownBy(() -> codec.deserialize(number, Integer.class));
            assertThatExceptionOfType(CodecMatrixException.class)
                    .isThrownBy(() -> codec.deserialize(number, BigInteger.class));
        }
    }

    @Test
    void readsEpochMillisecondsOnlyForTimestampRecordComponents() {
        JsonCodec codec = codec();
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("1", Instant.class));
        TypeRef<List<Instant>> instants = new TypeRef<>() {
        };
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("[1]", instants));
        TimestampToEventResponse response = codec.deserialize("{\"event_id\":\"$a:b\",\"origin_server_ts\":1}",
                TimestampToEventResponse.class);
        assertThat(response.originServerTs()).isEqualTo(Instant.ofEpochMilli(1));
        GenericHolderOfInstant generic = codec.deserialize("{\"box\":{\"value\":1,\"items\":[2]}}",
                GenericHolderOfInstant.class);
        assertThat(generic.box().value()).isEqualTo(Instant.ofEpochMilli(1));
        assertThat(generic.box().items()).containsExactly(Instant.ofEpochMilli(2));
    }

    @Test
    void buildsGenericArraysWithTheRequestedComponentType() {
        List<String>[] lists = codec().deserialize("[[\"a\"]]", new TypeRef<List<String>[]>() {
        });
        assertThat(lists).hasSize(1);
        assertThat(lists[0]).containsExactly("a");
    }

    @Test
    void rejectsCollectionClassesItCannotBuild() {
        JsonCodec codec = codec();
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("[1]", Map.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", List.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("{}", HashMap.class));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("[]", ArrayList.class));
        assertThat(codec.deserialize("[\"a\"]", Set.class)).isInstanceOf(Set.class);
    }

    @Test
    void writesTimestampRecordComponentsAsEpochMilliseconds() {
        JsonCodec codec = codec();
        TimestampToEventResponse response = new TimestampToEventResponse(new EventId("$a:b"),
                Instant.ofEpochMilli(1000));
        assertThat(codec.serialize(response)).isEqualTo("{\"event_id\":\"$a:b\",\"origin_server_ts\":1000}");
        GenericHolderOfInstant holder = new GenericHolderOfInstant(new GenericBox<>(Instant.ofEpochMilli(1),
                List.of(Instant.ofEpochMilli(2)), Map.of("k", Instant.ofEpochMilli(3))));
        String json = codec.serialize(holder);
        assertThat(json).isEqualTo("{\"box\":{\"items\":[2],\"named\":{\"k\":3},\"value\":1}}");
        assertThat(codec.deserialize(json, GenericHolderOfInstant.class)).isEqualTo(holder);
        assertThat(codec.serialize(Instant.EPOCH)).isEqualTo("\"1970-01-01T00:00:00Z\"");
    }

    @Test
    void rejectsEnumsWithoutDeclaredWireValueInBothDirections() {
        JsonCodec codec = codec();
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.serialize(UndeclaredEnum.VALUE));
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("\"VALUE\"", UndeclaredEnum.class));
    }

    /** An enum which does not declare its wire value. */
    public enum UndeclaredEnum {
        VALUE
    }

    /** A record declaring a generic record of timestamps. */
    public record GenericHolderOfInstant(GenericBox<Instant> box) {
    }

    /** A generic record, standing for the types declared by applications and add-ons. */
    public record GenericBox<T>(T value, List<T> items, Map<String, T> named) {
    }

    /** A record declaring a generic record with a fixed type argument. */
    public record GenericHolder(GenericBox<Boolean> box) {
    }

    /** A one-component record that is not an SDK identifier: scalar decoding must not construct it. */
    public record NonIdentifierRecord(String value) {
    }

    private static final UserId ALICE = new UserId("@alice:example.org");
    private static final DeviceId DEVICE = new DeviceId("DEVICE");
    private static final KeyId DEVICE_KEY = new KeyId(KeyAlgorithm.ED25519, "DEVICE");

    @Test
    void roundTripsIdentifierAndKeyIdentifierMapKeys() {
        DeviceKeys keys = new DeviceKeys(ALICE, DEVICE, List.of(), Map.of(DEVICE_KEY, "public"),
                Map.of(ALICE, Map.of(DEVICE_KEY, "signature")));

        String json = codec().serialize(keys, JsonSerializationMode.CANONICAL_JSON);

        assertThat(json).contains("\"keys\":{\"ed25519:DEVICE\":\"public\"}",
                "\"signatures\":{\"@alice:example.org\":{\"ed25519:DEVICE\":\"signature\"}}");
        assertThat(codec().deserialize(json, DeviceKeys.class)).isEqualTo(keys);
    }

    @Test
    void roundTripsAlgorithmMapKeys() {
        TypeRef<Map<KeyAlgorithm, Integer>> type = new TypeRef<>() {
        };

        String json = codec().serialize(Map.of(KeyAlgorithm.SIGNED_CURVE25519, 1));

        assertThat(json).isEqualTo("{\"signed_curve25519\":1}");
        assertThat(codec().deserialize(json, type)).containsEntry(KeyAlgorithm.SIGNED_CURVE25519, 1);
    }

    @Test
    void rejectsInvalidKeyIdentifiersAndUnsupportedMapKeys() {
        TypeRef<Map<KeyId, String>> type = new TypeRef<>() {
        };
        JsonCodec codec = codec();
        for (String key : List.of("ed25519", "ED25519:DEVICE", "unknown:DEVICE")) {
            String json = "{\"" + key + "\":\"v\"}";
            assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize(json, type));
        }
        Map<Integer, String> unsupported = Map.of(1, "value");
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.serialize(unsupported));
    }

    @Test
    void roundTripsUnsignedAndSignedOneTimeKeys() {
        SignedKey signed = new SignedKey("signed", Map.of(ALICE, Map.of(DEVICE_KEY, "signature")));
        SignedKey fallback = new SignedKey("fallback", Map.of(), true);
        KeyId unsignedId = new KeyId(KeyAlgorithm.CURVE25519, "AAAA");
        KeyId signedId = new KeyId(KeyAlgorithm.SIGNED_CURVE25519, "BBBB");
        KeysUploadRequest request = new KeysUploadRequest(null,
                Map.of(unsignedId, new Key("unsigned"), signedId, signed), Map.of(signedId, fallback));

        String json = codec().serialize(request, JsonSerializationMode.CANONICAL_JSON);
        KeysUploadRequest decoded = codec().deserialize(json, KeysUploadRequest.class);

        assertThat(json).contains("\"curve25519:AAAA\":\"unsigned\"", "\"fallback\":true");
        assertThat(codec().serialize(signed)).doesNotContain("\"fallback\"");
        assertThat(decoded).isEqualTo(request);
    }

    @Test
    void decodesClaimedAndQueriedKeys() {
        KeysClaimResponse claimed = codec().deserialize("""
                {"one_time_keys":{"@alice:example.org":{"DEVICE":{
                  "curve25519:AAAA":"unsigned",
                  "signed_curve25519:BBBB":{"key":"signed","signatures":{}}}}}}
                """, KeysClaimResponse.class);
        KeysQueryResponse queried = codec().deserialize("""
                {"device_keys":{"@alice:example.org":{"DEVICE":{"user_id":"@alice:example.org","device_id":"DEVICE",
                  "algorithms":[],"keys":{"ed25519:DEVICE":"public"},"signatures":{}}}}}
                """, KeysQueryResponse.class);

        assertThat(claimed.oneTimeKeys().get(ALICE).get(DEVICE).values()).containsExactlyInAnyOrder(new Key("unsigned"),
                new SignedKey("signed", Map.of()));
        assertThat(queried.deviceKeys().get(ALICE).get(DEVICE).keys()).containsEntry(DEVICE_KEY, "public");
        JsonCodec codec = codec();
        assertThatExceptionOfType(CodecMatrixException.class)
                .isThrownBy(() -> codec.deserialize("{\"key\":\"signed\"}", SignedKey.class));
        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(() -> codec.deserialize("1", Key.class));
    }

    @Test
    void writesNestedUnknownEventContentAsRawContent() {
        var content = new UnknownEventContent("org.example.custom", Map.of("value", 1));

        String json = codec().serialize(Map.of(ALICE, Map.of(DEVICE, content)));

        assertThat(json).isEqualTo("{\"@alice:example.org\":{\"DEVICE\":{\"value\":1}}}");
    }

    @Test
    void writesCompleteSignedDeviceAndCrossSigningKeys() {
        Map<UserId, Map<KeyId, String>> signatures = Map.of(ALICE, Map.of(DEVICE_KEY, "signature"));
        KeyId masterKey = new KeyId(KeyAlgorithm.ED25519, "master+key");
        Signed deviceKeys = new DeviceKeys(ALICE, DEVICE, List.of(), Map.of(DEVICE_KEY, "public"), signatures);
        Signed crossSigningKey = new CrossSigningKey(ALICE, List.of(CrossSigningKeyUsage.MASTER),
                Map.of(masterKey, "master+key"), signatures);

        String json = codec().serialize(Map.of(ALICE, Map.of("DEVICE", deviceKeys, "master+key", crossSigningKey)),
                JsonSerializationMode.CANONICAL_JSON);

        assertThat(json).isEqualTo("{\"@alice:example.org\":{"
                + "\"DEVICE\":{\"algorithms\":[],\"device_id\":\"DEVICE\",\"keys\":{\"ed25519:DEVICE\":\"public\"},"
                + "\"signatures\":{\"@alice:example.org\":{\"ed25519:DEVICE\":\"signature\"}},"
                + "\"user_id\":\"@alice:example.org\"},"
                + "\"master+key\":{\"keys\":{\"ed25519:master+key\":\"master+key\"},"
                + "\"signatures\":{\"@alice:example.org\":{\"ed25519:DEVICE\":\"signature\"}},"
                + "\"usage\":[\"master\"],\"user_id\":\"@alice:example.org\"}}}");
    }

    @Test
    void decodesSignatureUploadFailures() {
        SignaturesUploadResponse response = codec().deserialize("""
                {"failures":{"@alice:example.org":{"DEVICE":
                  {"errcode":"M_INVALID_SIGNATURE","error":"Invalid signature"}}}}
                """, SignaturesUploadResponse.class);

        assertThat(response.failures()).containsExactly(Map.entry(ALICE,
                Map.of("DEVICE", new SignatureUploadFailure("M_INVALID_SIGNATURE", "Invalid signature"))));
    }

    @Test
    void writesTypedToDeviceContent() {
        RoomKeyRequest content = new RoomKeyRequest(RequestAction.REQUEST_CANCELLATION, null, "request", DEVICE, null);

        String json = codec().serialize(new ToDeviceRequest(Map.of(ALICE, Map.of(DEVICE, content))));

        assertThat(json).contains("{\"messages\":{\"@alice:example.org\":{\"DEVICE\":{",
                "\"action\":\"request_cancellation\"", "\"request_id\":\"request\"",
                "\"requesting_device_id\":\"DEVICE\"");
    }
}
