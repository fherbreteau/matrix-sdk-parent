package io.github.fherbreteau.matrix_client.core.codec;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Duration;
import java.net.URI;
import java.time.Instant;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.model.auth.LoginFlowsResponse;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.account.EmailAddress;
import io.github.fherbreteau.matrix_client.model.room.Direction;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.call.CallVersion;
import io.github.fherbreteau.matrix_client.model.push.PushAction;
import io.github.fherbreteau.matrix_client.model.events.message.UnknownRoomMessage;
import io.github.fherbreteau.matrix_client.model.events.space.SpaceChild;
import io.github.fherbreteau.matrix_client.model.push.PushValue;

class ModelJsonMapperTest {
    @Test
    void writesUnionsInTheirWireForm() {
        assertThat(ModelJsonMapper.toJsonValue(new PushValue.StringValue("d"))).isEqualTo("d");
        assertThat(ModelJsonMapper.toJsonValue(new PushValue.IntegerValue(7))).isEqualTo(7L);
        assertThat(ModelJsonMapper.toJsonValue(new PushValue.BooleanValue(true))).isEqualTo(true);
        assertThat(ModelJsonMapper.toJsonValue(new PushValue.NullValue())).isNull();
        assertThat(ModelJsonMapper.toJsonValue(CallVersion.V1)).isEqualTo("1");
        assertThat(ModelJsonMapper.toJsonValue(CallVersion.V0)).isEqualTo(0L);
        assertThat(ModelJsonMapper.toJsonValue(new IdentityServer.BaseUrl.Url(URI.create("https://id.example.org"))))
                .isEqualTo("https://id.example.org");
        assertThat(ModelJsonMapper.toJsonValue(new IdentityServer.BaseUrl.NoIdentityServer())).isNull();
        assertThat(ModelJsonMapper.toJsonValue(new PushAction.Notify())).isEqualTo("notify");
        assertThat(ModelJsonMapper.toJsonValue(new PushAction.SetTweak("highlight", null)))
                .isEqualTo(Map.of("set_tweak", "highlight"));
        assertThat(ModelJsonMapper.toJsonValue(new PushAction.SetTweak("sound", new PushValue.StringValue("default"))))
                .isEqualTo(Map.of("set_tweak", "sound", "value", "default"));
    }

    @Test
    void readsPushActionsAndSkipsTheHistoricalOnes() {
        Map<String, Object> nullValue = new LinkedHashMap<>();
        nullValue.put("set_tweak", "custom");
        nullValue.put("value", null);
        List<Object> actions = List.of("dont_notify", "notify", "coalesce", Map.of("set_tweak", "highlight"),
                Map.of("set_tweak", "sound", "value", "default"), nullValue);
        Type type = new TypeRef<List<PushAction>>() {
        }.type();

        assertThat(ModelJsonMapper.<Object>fromJsonValue(actions, type, (value, target) -> value))
                .isEqualTo(List.of(new PushAction.Notify(), new PushAction.SetTweak("highlight", null),
                        new PushAction.SetTweak("sound", new PushValue.StringValue("default")),
                        new PushAction.SetTweak("custom", new PushValue.NullValue())));
        assertThat(ModelJsonMapper
                .toPushAction(Map.of("set_tweak", "custom", "value", ModelJsonMapper.ExplicitNull.INSTANCE)))
                .isEqualTo(new PushAction.SetTweak("custom", new PushValue.NullValue()));
        assertThat(ModelJsonMapper.isIgnoredElement(String.class, "dont_notify")).isFalse();
        assertThat(ModelJsonMapper.isIgnoredElement(PushAction.class, "notify")).isFalse();
    }

    @Test
    void rejectsValuesThatAreNotPushActions() {
        for (Object value : List.of("dont_notify", 1, Map.of("value", true), Map.of("set_tweak", 1),
                Map.of("set_tweak", "x", "value", Map.of()), Map.of("set_tweak", "x", "value", 1.5))) {
            assertThatIllegalArgumentException().isThrownBy(() -> ModelJsonMapper.toPushAction(value));
        }
    }

    private record Fixture(String displayName, Map<String, Object> otherProperties) {
    }

    private record TreeObject(Map<String, Object> values) {
    }

    private static ModelJsonMapper.JsonTreeAdapter<Object> testTreeAdapter() {
        return ModelJsonMapper.jsonTreeAdapter(Objects::isNull, TreeObject.class::isInstance,
                value -> value instanceof List<?>, String.class::isInstance, Boolean.class::isInstance,
                Integer.class::isInstance, BigDecimal.class::isInstance, String.class::cast, Boolean.class::cast,
                Integer.class::cast, BigDecimal.class::cast,
                value -> ((TreeObject) value).values().entrySet().stream().<Map.Entry<String, Object>>map(
                        entry -> new AbstractMap.SimpleImmutableEntry<>(entry.getKey(), (Object) entry.getValue()))
                        .toList(),
                value -> ((List<?>) value).stream().map(Object.class::cast).toList());
    }

    private record SinglePropertyFixture(String name) {
    }

    private record NumberPropertyFixture(Integer number) {
    }

    private record AlternateFixture(String displayName) {
    }

    private record NonPublicIdentifier(String value) {
    }

    private record InvalidExtrasFixture(Map<?, ?> otherProperties) {
    }

    private record ValidExtrasFixture(Map<String, Object> otherProperties) {
    }

    private record RejectingFixture(String value) {
        private RejectingFixture {
            if (value.equals("reject"))
                throw new IllegalArgumentException("rejected fixture value");
        }
    }

    private record ConvertibleFixture(IdentityServer.BaseUrl baseUrl) {
    }

    private record IdentityServerNameFixture(String identityServer) {
    }

    private record IdentityServerUrlFixture(IdentityServer.BaseUrl baseUrl) {
    }

    private record DiscoveryIdentityFixture(ServerDiscoveryInformation.IdentityServerInfo identityServer) {
    }

    private record AnotherDiscoveryIdentityFixture(ServerDiscoveryInformation.IdentityServerInfo identityServer,
            Map<String, Object> otherProperties) {
    }

    private record NormalizedFixture(List<String> via) {
    }

    private record ScalarIdentifier(String value) {
    }

    private record SimpleRecord(String value) {
    }

    private static Object convertValue(Object value, Type type) {
        if (ModelJsonMapper.isExplicitNull(value))
            return type == String.class ? "" : null;
        if (value instanceof String text && type == String.class)
            return text;
        return value;
    }

    @Test
    void convertsRecordsAndFlattensExtrasInInsertionOrder() {
        Map<String, Object> extras = new LinkedHashMap<>();
        extras.put("extra", List.of(new RoomId("!room:example.org")));

        Object converted = ModelJsonMapper.toJsonValue(new Fixture("Alice", extras));

        assertThat(converted).isEqualTo(Map.of("display_name", "Alice", "extra", List.of("!room:example.org")));
        assertThat(((Map<?, ?>) converted).keySet().stream().map(Object::toString).toList())
                .containsExactly("display_name", "extra");
    }

    @Test
    void rejectsNonStringMapKeys() {
        assertThatIllegalArgumentException().isThrownBy(() -> ModelJsonMapper.toJsonValue(Map.of(1, "value")));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelJsonMapper.toJsonValue(new InvalidExtrasFixture(Map.of(1, "value"))));
        assertThat(ModelJsonMapper.toJsonValue(new ValidExtrasFixture(null))).isEqualTo(Map.of());
        assertThat(ModelJsonMapper.toNeutralJsonValue(null, testTreeAdapter())).isNull();
        assertThat(ModelJsonMapper.toNeutralJsonValue("value", testTreeAdapter())).isEqualTo("value");
        assertThat(ModelJsonMapper.toNeutralJsonValue(Boolean.TRUE, testTreeAdapter())).isEqualTo(true);
        assertThat(ModelJsonMapper.toNeutralJsonValue(3, testTreeAdapter())).isEqualTo(3);
        assertThat(ModelJsonMapper.toNeutralJsonValue(new BigDecimal("1.5"), testTreeAdapter()))
                .isEqualTo(new BigDecimal("1.5"));
        assertThat(ModelJsonMapper.toNeutralJsonValue(new TreeObject(Map.of("key", "value")), testTreeAdapter()))
                .isEqualTo(Map.of("key", "value"));
        assertThat(ModelJsonMapper.toNeutralJsonValue(List.of("one", "two"), testTreeAdapter()))
                .isEqualTo(List.of("one", "two"));
    }

    @Test
    void recursivelyFreezesAddOnRecordAndNeutralTreeCollections() {
        Map<String, Object> nested = new LinkedHashMap<>();
        nested.put("nullable", null);
        List<Object> items = new ArrayList<>();
        items.add(null);
        items.add(new LinkedHashMap<>(Map.of("name", "value")));
        nested.put("items", items);
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("values", nested);

        TreeObject converted = (TreeObject) ModelJsonMapper.fromJsonRecord(source, TreeObject.class,
                ModelJsonMapperTest::convertValue);
        assertThat(converted.values().keySet()).containsExactly("nullable", "items");
        nested.put("late", "change");
        assertThat(converted.values().keySet()).containsExactly("nullable", "items");
        assertThat(converted.values()).containsEntry("nullable", null);
        assertThat((List<?>) converted.values().get("items")).hasSize(2);
        Map<String, Object> values = converted.values();
        assertThatThrownBy(() -> values.put("late", "value")).isInstanceOf(UnsupportedOperationException.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> neutral = (Map<String, Object>) ModelJsonMapper
                .toNeutralJsonValue(new TreeObject(Map.of("nullable", "value")), testTreeAdapter());
        assertThatThrownBy(() -> neutral.put("later", "value")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void serializesProtocolEnumsUsingTheirWireValue() {
        assertThat(ModelJsonMapper.toJsonValue(Membership.KNOCK)).isEqualTo("knock");
        assertThat(ModelJsonMapper.toJsonValue(Direction.FORWARD)).isEqualTo("f");
    }

    @Test
    void serializesIdentifierRecordsAsTheirStringValue() {
        assertThat(ModelJsonMapper.toJsonValue(new RoomId("!room:example.org"))).isEqualTo("!room:example.org");
        assertThat(ModelJsonMapper.toJsonValue(new UserId("@alice:example.org"))).isEqualTo("@alice:example.org");
        assertThat(ModelJsonMapper.toJsonValue(new EventId("$event:example.org"))).isEqualTo("$event:example.org");
        assertThat(ModelJsonMapper.toJsonValue(new DeviceId("DEV"))).isEqualTo("DEV");
        assertThat(ModelJsonMapper.toJsonValue(new RoomAlias("#alias:example.org"))).isEqualTo("#alias:example.org");
        assertThat(ModelJsonMapper.toJsonValue(new RoomIdOrAlias("!room:example.org"))).isEqualTo("!room:example.org");
        assertThat(ModelJsonMapper.toJsonValue(new EmailAddress("alice@example.org"))).isEqualTo("alice@example.org");
    }

    @Test
    void convertsIdentifierRecordStringsThroughFromJsonClass() {
        BiFunction<Object, Type, Object> passthrough = (value, type) -> value;
        assertThat(ModelJsonMapper.fromJsonValue("!room:example.org", RoomId.class, passthrough))
                .isEqualTo(new RoomId("!room:example.org"));
        assertThat(ModelJsonMapper.fromJsonValue("@alice:example.org", UserId.class, passthrough))
                .isEqualTo(new UserId("@alice:example.org"));
        assertThat(ModelJsonMapper.fromJsonValue("$event:example.org", EventId.class, passthrough))
                .isEqualTo(new EventId("$event:example.org"));
        assertThat(ModelJsonMapper.fromJsonValue("DEV", DeviceId.class, passthrough)).isEqualTo(new DeviceId("DEV"));
        assertThat(ModelJsonMapper.fromJsonValue("#alias:example.org", RoomAlias.class, passthrough))
                .isEqualTo(new RoomAlias("#alias:example.org"));
        assertThat(ModelJsonMapper.fromJsonValue("!room:example.org", RoomIdOrAlias.class, passthrough))
                .isEqualTo(new RoomIdOrAlias("!room:example.org"));
        assertThat(ModelJsonMapper.fromJsonValue("alice@example.org", EmailAddress.class, passthrough))
                .isEqualTo(new EmailAddress("alice@example.org"));
    }

    @Test
    void constructsRecordsFromOrderedValuesAndCapturesTypedExtras() {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("display_name", "Alice");
        source.put("unknown", "extra");
        BiFunction<Object, Type, Object> fallback = ModelJsonMapperTest::convertValue;

        Object mapped = ModelJsonMapper.fromJsonRecord(source, Fixture.class, fallback);

        assertThat(mapped).isEqualTo(new Fixture("Alice", Map.of("unknown", "extra")));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of("displayName", "Bob"), Fixture.class, fallback))
                .isEqualTo(new Fixture("Bob", Map.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> ModelJsonMapper.fromJsonRecord(Map.of("value", "reject"),
                RejectingFixture.class, (value, type) -> value));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of("number", 3), NumberPropertyFixture.class,
                (value, type) -> value)).isEqualTo(new NumberPropertyFixture(3));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of("display_name", "Carol"), AlternateFixture.class, fallback))
                .isEqualTo(new AlternateFixture("Carol"));
        Map<String, Object> nonStringIdentityBaseUrl = new LinkedHashMap<>();
        nonStringIdentityBaseUrl.put("base_url", 123);
        assertThat(
                ModelJsonMapper.fromJsonRecord(nonStringIdentityBaseUrl, IdentityServer.class, (value, type) -> null))
                .isEqualTo(new IdentityServer(null, Map.of("base_url", 123)));
        Map<String, Object> explicitNullIdentityBaseUrl = new LinkedHashMap<>();
        explicitNullIdentityBaseUrl.put("base_url", null);
        assertThat(ModelJsonMapper.fromJsonRecord(explicitNullIdentityBaseUrl, IdentityServer.class,
                (value, type) -> new IdentityServer.BaseUrl.NoIdentityServer()))
                .isEqualTo(new IdentityServer(new IdentityServer.BaseUrl.NoIdentityServer(), Map.of()));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of("base_url", "not-a-url"), ConvertibleFixture.class,
                (value, type) -> new IdentityServer.BaseUrl.Url(URI.create((String) value))))
                .isEqualTo(new ConvertibleFixture(new IdentityServer.BaseUrl.Url(URI.create("not-a-url"))));
        Map<String, Object> absentIdentityServer = new LinkedHashMap<>();
        absentIdentityServer.put("base_url", null);
        assertThat(ModelJsonMapper.fromJsonRecord(absentIdentityServer, IdentityServerUrlFixture.class,
                (value, type) -> null)).isEqualTo(new IdentityServerUrlFixture(null));
        var identityPreference = ModelJsonMapper.fromJsonRecord(absentIdentityServer, IdentityServer.class,
                (value, type) -> new IdentityServer.BaseUrl.NoIdentityServer());
        assertThat(((IdentityServer) identityPreference).baseUrl())
                .isEqualTo(new IdentityServer.BaseUrl.NoIdentityServer());
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of(), DiscoveryIdentityFixture.class, (value, type) -> value))
                .isEqualTo(new DiscoveryIdentityFixture(null));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of("identityServer", "url"), IdentityServerNameFixture.class,
                (value, type) -> value)).isEqualTo(new IdentityServerNameFixture("url"));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of(), IdentityServerNameFixture.class, (value, type) -> value))
                .isEqualTo(new IdentityServerNameFixture(null));
        Map<String, Object> homeserverInfo = new LinkedHashMap<>();
        homeserverInfo.put("m.homeserver", "hs");
        var discoveryIdentity = ModelJsonMapper.fromJsonRecord(homeserverInfo, DiscoveryIdentityFixture.class,
                (value, type) -> null);
        assertThat(discoveryIdentity).isEqualTo(new DiscoveryIdentityFixture(null));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of("m.identity_server", "url"), DiscoveryIdentityFixture.class,
                (value, type) -> new ServerDiscoveryInformation.IdentityServerInfo(URI.create((String) value))))
                .isEqualTo(new DiscoveryIdentityFixture(
                        new ServerDiscoveryInformation.IdentityServerInfo(URI.create("url"))));
        Map<String, Object> serverDiscoveryPayload = Map.of("m.homeserver", Map.of("base_url", "https://hs.example"));
        var serverDiscovery = ModelJsonMapper.fromJsonRecord(serverDiscoveryPayload, ServerDiscoveryInformation.class,
                (value, type) -> {
                    if (type == ServerDiscoveryInformation.HomeServerInfo.class) {
                        Map<?, ?> homeServer = (Map<?, ?>) value;
                        return new ServerDiscoveryInformation.HomeServerInfo(
                                URI.create((String) homeServer.get("base_url")));
                    }
                    return value;
                });
        assertThat(((ServerDiscoveryInformation) serverDiscovery).homeServer().baseUrl())
                .isEqualTo(URI.create("https://hs.example"));
        assertThat(((ServerDiscoveryInformation) serverDiscovery).identityServer()).isNull();
        Map<String, Object> discoverySource = new LinkedHashMap<>();
        discoverySource.put("m.homeserver", "hs");
        discoverySource.put("m.identity_server", "is");
        BiFunction<Object, Type, Object> discoveryFallback = (value, type) -> {
            if (type == ServerDiscoveryInformation.IdentityServerInfo.class)
                return new ServerDiscoveryInformation.IdentityServerInfo(URI.create((String) value));
            if (type == ServerDiscoveryInformation.HomeServerInfo.class)
                return new ServerDiscoveryInformation.HomeServerInfo(URI.create((String) value));
            return value;
        };
        var populatedDiscovery = ModelJsonMapper.fromJsonRecord(discoverySource, ServerDiscoveryInformation.class,
                discoveryFallback);
        assertThat(((ServerDiscoveryInformation) populatedDiscovery).identityServer().baseUrl())
                .isEqualTo(URI.create("is"));
        var mappedIdentity = ModelJsonMapper.fromJsonRecord(Map.of("m.identity_server", "is"),
                AnotherDiscoveryIdentityFixture.class,
                (value, type) -> new ServerDiscoveryInformation.IdentityServerInfo(URI.create((String) value)));
        assertThat(((AnotherDiscoveryIdentityFixture) mappedIdentity).identityServer().baseUrl())
                .isEqualTo(URI.create("is"));
        assertThat(((AnotherDiscoveryIdentityFixture) mappedIdentity).otherProperties()).isEmpty();
    }

    @Test
    void distinguishesExplicitNullFromAbsentAndNormalizesFields() {
        assertThat(ModelJsonMapper.isExplicitNull(ModelJsonMapper.ExplicitNull.INSTANCE)).isTrue();
        assertThat(ModelJsonMapper.isExplicitNull(null)).isFalse();
        assertThat(ModelJsonMapper.fromJsonValue(ModelJsonMapper.ExplicitNull.INSTANCE, String.class,
                (value, type) -> ModelJsonMapper.isExplicitNull(value) ? "explicit-null" : value))
                .isEqualTo("explicit-null");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("order", 10);
        payload.put("via", null);
        payload.put("order", "not-valid-☃");
        payload.put("allow_ip_literals", "unexpected");
        var child = ModelJsonMapper.fromJsonRecord(payload, SpaceChild.class, ModelJsonMapperTest::convertValue);

        assertThat(child).isInstanceOf(SpaceChild.class);
        Map<String, Object> nullViaRecord = new LinkedHashMap<>();
        nullViaRecord.put("via", null);
        assertThat(ModelJsonMapper.fromJsonRecord(nullViaRecord, NormalizedFixture.class,
                (value, type) -> type instanceof ParameterizedType ? List.of() : value))
                .isEqualTo(new NormalizedFixture(List.of()));

        Map<String, Object> nullOrder = new LinkedHashMap<>();
        nullOrder.put("order", null);
        assertThat(ModelJsonMapper.fromJsonRecord(nullOrder, OrderFixture.class,
                (value, type) -> ModelJsonMapper.isExplicitNull(value) ? null : value))
                .isEqualTo(new OrderFixture(null));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of("order", "x".repeat(51)), OrderFixture.class,
                (value, type) -> value)).isEqualTo(new OrderFixture(null));
        BiFunction<Object, Type, Object> normalizingFallback = (value, type) -> {
            if (ModelJsonMapper.isExplicitNull(value)) {
                if (type instanceof ParameterizedType parameterizedType && parameterizedType.getRawType() == List.class)
                    return List.of();
                if (type == String.class)
                    return "";
                return null;
            }
            return value;
        };
        Map<String, Object> nullVia = new LinkedHashMap<>();
        nullVia.put("via", null);
        assertThat(ModelJsonMapper.fromJsonRecord(nullVia, ViaFixture.class, normalizingFallback))
                .isEqualTo(new ViaFixture(List.of()));
        Map<String, Object> nullCandidate = new LinkedHashMap<>();
        nullCandidate.put("candidate", null);
        assertThat(ModelJsonMapper.fromJsonRecord(nullCandidate, CandidateFixture.class, normalizingFallback))
                .isEqualTo(new CandidateFixture(""));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of("order", "valid-123"), OrderFixture.class,
                (value, type) -> value)).isEqualTo(new OrderFixture("valid-123"));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of("order", 42), OrderFixture.class, (value, type) -> value))
                .isEqualTo(new OrderFixture(null));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of("alias", ""), AliasFixture.class, normalizingFallback))
                .isEqualTo(new AliasFixture(null));
        Map<String, Object> nullAlias = new LinkedHashMap<>();
        nullAlias.put("alias", null);
        assertThat(ModelJsonMapper.fromJsonRecord(nullAlias, AliasFixture.class,
                (value, type) -> ModelJsonMapper.isExplicitNull(value) ? null : value))
                .isEqualTo(new AliasFixture(null));
        assertThat(ModelJsonMapper.fromJsonRecord(Map.of("allow_ip_literals", "unexpected"), AllowIpFixture.class,
                (value, type) -> value)).isEqualTo(new AllowIpFixture(true));
    }

    private record TypedFixture(Map<String, RoomId> otherProperties) {
    }

    private record NullTypedFixture(Map<String, RoomId> otherProperties) {
    }

    private record UnionFixture(IdentityServer.BaseUrl baseUrl, PushValue pushValue) {
    }

    private record EventContentFixture(Map<String, Object> content) {
    }

    private record AliasFixture(String alias) {
    }

    private record ViaFixture(List<String> via) {
    }

    private record CandidateFixture(String candidate) {
    }

    private record OrderFixture(String order) {
    }

    private record AllowIpFixture(Boolean allowIpLiterals) {
    }

    private record NestedTypedFixture(Map<String, List<RoomId>> otherProperties) {
    }

    @Test
    void recursivelyConvertsNeutralJsonContainers() {
        BiFunction<Object, Type, Object> fallback = (value, type) -> {
            if (type == RoomId.class)
                return new RoomId((String) value);
            return value;
        };
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("rooms", List.of("!one:example.org", "!two:example.org"));
        Object converted = ModelJsonMapper.fromJsonValue(source, new TypeRef<Map<String, List<RoomId>>>() {
        }.type(), fallback);

        assertThat(converted)
                .isEqualTo(Map.of("rooms", List.of(new RoomId("!one:example.org"), new RoomId("!two:example.org"))));
        Map<String, Object> eventContent = new LinkedHashMap<>();
        Map<String, Object> nestedEventContent = new LinkedHashMap<>();
        nestedEventContent.put("nested", Arrays.asList(1, true, null));
        eventContent.put("later", nestedEventContent);
        Object convertedEvent = ModelJsonMapper.fromJsonValue(Map.of("content", eventContent),
                EventContentFixture.class, fallback);
        assertThat(convertedEvent).isEqualTo(new EventContentFixture(eventContent));
        assertThat(ModelJsonMapper.fromJsonValue(List.of("!one:example.org"), RoomId[].class, fallback))
                .isEqualTo(new RoomId[] { new RoomId("!one:example.org") });
        assertThat(ModelJsonMapper.fromJsonValue(List.of("!one:example.org"), new TypeRef<RoomId[]>() {
        }.type(), fallback)).isEqualTo(new RoomId[] { new RoomId("!one:example.org") });
        assertThat(ModelJsonMapper.fromJsonValue(List.of("one", "two"), new TypeRef<String[]>() {
        }.type(), fallback)).isEqualTo(new String[] { "one", "two" });
        assertThat(ModelJsonMapper.fromJsonValue("!room:example.org", RoomId.class, fallback))
                .isEqualTo(new RoomId("!room:example.org"));
        assertThat(ModelJsonMapper.fromJsonValue("value", SimpleRecord.class, fallback)).isEqualTo("value");
        assertThat(ModelJsonMapper.convertScalar("value", String.class, fallback)).isEqualTo("value");
        assertThat(ModelJsonMapper.convertScalar("!room:example.org", RoomId.class, fallback))
                .isEqualTo(new RoomId("!room:example.org"));
        assertThat(ModelJsonMapper.convertScalar("value", List.class, fallback)).isEqualTo("value");
        assertThat(ModelJsonMapper.convertScalar(Boolean.TRUE, Boolean.class, fallback)).isEqualTo(true);
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelJsonMapper.convertScalar("true", Boolean.class, fallback));
        assertThat(ModelJsonMapper.convertScalar(new BigDecimal("2"), Integer.class, fallback)).isEqualTo(2);
        assertThat(ModelJsonMapper.convertScalar(3, Long.class, fallback)).isEqualTo(3L);
        assertThat(ModelJsonMapper.convertScalar(4, Byte.class, fallback)).isEqualTo((byte) 4);
        assertThat(ModelJsonMapper.convertScalar(5, Short.class, fallback)).isEqualTo((short) 5);
        assertThat(ModelJsonMapper.convertScalar(7, BigInteger.class, fallback)).isEqualTo(BigInteger.valueOf(7));
        assertThat(ModelJsonMapper.convertScalar(2, BigDecimal.class, fallback)).isEqualTo(new BigDecimal("2"));
        assertThat(ModelJsonMapper.convertScalar(null, Type.class, fallback)).isNull();
        assertThatExceptionOfType(ClassCastException.class)
                .isThrownBy(() -> ModelJsonMapper.convertScalar("not-a-number", Integer.class, fallback));
        assertThat(ModelJsonMapper.fromJsonValue("value", PushValue.class, fallback))
                .isEqualTo(new PushValue.StringValue("value"));
        assertThat(ModelJsonMapper.fromJsonValue(Boolean.TRUE, PushValue.class, fallback))
                .isEqualTo(new PushValue.BooleanValue(true));
        assertThat(ModelJsonMapper.fromJsonValue(1, PushValue.class, fallback))
                .isEqualTo(new PushValue.IntegerValue(1));
        assertThat(ModelJsonMapper.fromJsonValue("value", Object.class, fallback)).isEqualTo("value");
        Map<String, Object> explicitNullUnions = new LinkedHashMap<>();
        explicitNullUnions.put("base_url", null);
        explicitNullUnions.put("push_value", null);
        assertThat(ModelJsonMapper.fromJsonValue(explicitNullUnions, UnionFixture.class, (value, type) -> {
            if (ModelJsonMapper.isExplicitNull(value) && type == IdentityServer.BaseUrl.class)
                return new IdentityServer.BaseUrl.NoIdentityServer();
            if (ModelJsonMapper.isExplicitNull(value) && type == PushValue.class)
                return new PushValue.NullValue();
            return value;
        })).isEqualTo(new UnionFixture(new IdentityServer.BaseUrl.NoIdentityServer(), new PushValue.NullValue()));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelJsonMapper.fromJsonValue("not-a-list", new TypeRef<List<String>>() {
                }.type(), fallback));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelJsonMapper.fromJsonValue(List.of("x"), new TypeRef<Map<String, String>>() {
                }.type(), fallback));
        assertThat(ModelJsonMapper.fromJsonValue(List.of("x", "y"), new TypeRef<java.util.Collection<String>>() {
        }.type(), fallback)).isEqualTo(List.of("x", "y"));
        assertThat(ModelJsonMapper.fromJsonValue(Map.of("one", 1), new TypeRef<Map<String, Integer>>() {
        }.type(), fallback)).isEqualTo(Map.of("one", 1));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelJsonMapper.fromJsonValue(Map.of("x", 1), new TypeRef<List<String>>() {
                }.type(), fallback));
        assertThat((Object[]) ModelJsonMapper.fromJsonValue(List.of(List.of("one"), List.of("two")),
                new TypeRef<List<String>[]>() {
                }.type(), fallback)).containsExactly(List.of("one"), List.of("two"));
        assertThat(ModelJsonMapper.fromJsonValue("not a record", Fixture.class, fallback)).isEqualTo("not a record");
        assertThat(ModelJsonMapper.exactInteger(new BigDecimal("5.0"), 0, 10)).isEqualByComparingTo("5");
        assertThatExceptionOfType(ArithmeticException.class)
                .isThrownBy(() -> ModelJsonMapper.exactInteger(1.5, null, null));
        assertThatExceptionOfType(NullPointerException.class)
                .isThrownBy(() -> ModelJsonMapper.exactInteger(null, null, null));
        assertThatExceptionOfType(ClassCastException.class)
                .isThrownBy(() -> ModelJsonMapper.exactInteger("1", null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> ModelJsonMapper.exactInteger(11, 0, 10));
    }

    @Test
    void capturesTypedExtraProperties() {
        Map<String, Object> source = Map.of("room", "!room:example.org");
        Object mapped = ModelJsonMapper.fromJsonRecord(source, TypedFixture.class,
                (value, type) -> new RoomId((String) value));

        assertThat(mapped).isEqualTo(new TypedFixture(Map.of("room", new RoomId("!room:example.org"))));

        Map<String, Object> nested = Map.of("rooms", List.of("!first:example.org", "!second:example.org"));
        Object nestedMapped = ModelJsonMapper.fromJsonRecord(nested, NestedTypedFixture.class,
                (value, type) -> new RoomId((String) value));
        assertThat(nestedMapped).isEqualTo(new NestedTypedFixture(
                Map.of("rooms", List.of(new RoomId("!first:example.org"), new RoomId("!second:example.org")))));
        Map<String, Object> nullTypedSource = new LinkedHashMap<>();
        nullTypedSource.put("room", null);
        Map<String, RoomId> nullTypedExtras = new LinkedHashMap<>();
        nullTypedExtras.put("room", null);
        assertThat(ModelJsonMapper.fromJsonRecord(nullTypedSource, NullTypedFixture.class, (value, type) -> null))
                .isEqualTo(new NullTypedFixture(nullTypedExtras));
    }

    @Test
    void convertsScalarCollectionsAndTemporalValues() {
        assertThat(ModelJsonMapper.parseDuration("123")).isEqualTo(Duration.ofMillis(123));
        assertThat(ModelJsonMapper.parseDuration("PT2S")).isEqualTo(Duration.ofSeconds(2));
        assertThat(ModelJsonMapper.toJsonValue(new ScalarIdentifier("identifier")))
                .isEqualTo(Map.of("value", "identifier"));
        assertThat(ModelJsonMapper.toJsonValue(new UserId("@alice:example.org"))).isEqualTo("@alice:example.org");
        assertThat(ModelJsonMapper.toJsonValue(new SinglePropertyFixture("name"))).isEqualTo(Map.of("name", "name"));
        assertThat(ModelJsonMapper.toJsonValue(new NonPublicIdentifier("hidden"))).isEqualTo(Map.of("value", "hidden"));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelJsonMapper.toJsonValue(new InvalidRecordFixture("x")));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelJsonMapper.toJsonValue(new ThrowingExtrasFixture(Map.of())));
        assertThat(ModelJsonMapper.toJsonValue(Duration.ofMillis(123))).isEqualTo(123L);
        assertThatIllegalArgumentException().isThrownBy(() -> ModelJsonMapper.toJsonValue(TestState.JOINED));
        assertThat(ModelJsonMapper.toJsonValue(new int[] { 1, 2 })).isEqualTo(List.of(1, 2));
        assertThat(ModelJsonMapper.toJsonValue(List.of("one", "two"))).isEqualTo(List.of("one", "two"));
        assertThat(ModelJsonMapper.toJsonValue(Map.of("time", Instant.parse("2024-01-01T00:00:00Z"))))
                .isEqualTo(Map.of("time", "2024-01-01T00:00:00Z"));
    }

    private enum TestState {
        JOINED
    }

    @Test
    void flattensAlternativeExtrasAndRejectsInvalidValues() {
        assertThat(ModelJsonMapper.toJsonValue(new OtherFixture(Map.of("key", "value"))))
                .isEqualTo(Map.of("key", "value"));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelJsonMapper.toJsonValue(new InvalidOtherFixture(Map.of(), "not-a-map")));
        assertThatIllegalArgumentException().isThrownBy(() -> ModelJsonMapper.toJsonValue(Map.of("key", new Object())));
    }

    private record OtherFixture(Map<String, Object> other) {
    }

    private record InvalidOtherFixture(Map<String, Object> other, String otherProperties) {
    }

    private record InvalidRecordFixture(String name) {
        @Override
        public String name() {
            throw new IllegalStateException("record accessor failed");
        }
    }

    private record ThrowingExtrasFixture(Map<String, Object> otherProperties) {
        @Override
        public Map<String, Object> otherProperties() {
            throw new IllegalStateException("record extras accessor failed");
        }
    }

    @Test
    void mapsNamespacedNamesOfModelRecordsOnly() {
        Class<?> capabilities = CapabilitiesResponse.Capabilities.class;
        assertThat(ModelJsonMapper.wireName(capabilities, "_3pidChanges")).isEqualTo("m.3pid_changes");
        assertThat(ModelJsonMapper.wireName(capabilities, "changePassword")).isEqualTo("m.change_password");
        assertThat(ModelJsonMapper.wireName(capabilities, "otherProperties")).isEqualTo("other_properties");
        assertThat(ModelJsonMapper.wireName(SyncResponse.RoomSummary.class, "heroes")).isEqualTo("m.heroes");
        assertThat(ModelJsonMapper.wireName(LoginFlowsResponse.LoginFlow.class, "getLoginToken"))
                .isEqualTo("get_login_token");
        assertThat(ModelJsonMapper.wireName(TextMessage.class, "mRelatesTo")).isEqualTo("m.relates_to");
        assertThat(ModelJsonMapper.wireName(TextMessage.class, "msgtype")).isEqualTo("msgtype");
        assertThat(ModelJsonMapper.wireName(TextMessage.class, "m")).isEqualTo("m");
        assertThat(ModelJsonMapper.wireName(ModelJsonMapperTest.class, "mRelatesTo")).isEqualTo("m_relates_to");
    }

    @Test
    void omitsOnlyAnEmptyOrAbsentNamespacedValue() {
        TextMessage plain = new TextMessage("hi", null, null, null, null, null, null);
        TextMessage edit = new TextMessage("hi", null, null, null, Map.of("body", "edited"), null, null);

        Map<?, ?> writtenPlain = (Map<?, ?>) ModelJsonMapper.toJsonValue(plain);
        Map<?, ?> writtenEdit = (Map<?, ?>) ModelJsonMapper.toJsonValue(edit);

        assertThat(writtenPlain.keySet()).map(String::valueOf).doesNotContain("m.new_content", "m.mentions",
                "m.relates_to");
        assertThat(writtenEdit.keySet()).map(String::valueOf).contains("m.new_content");
    }

    @Test
    void mapsMatrixSpecificNames() {
        assertThat(ModelJsonMapper.toWireName("sdpMid")).isEqualTo("sdpMid");
        assertThat(ModelJsonMapper.toWireName("m_custom")).isEqualTo("m_custom");
        assertThat(ModelJsonMapper.toWireName("mTz")).isEqualTo("mTz");
        assertThat(ModelJsonMapper.toWireName("mTopic")).isEqualTo("mTopic");
        assertThat(ModelJsonMapper.explicitWireName("homeServer")).isEqualTo("m.homeserver");
        assertThat(ModelJsonMapper.explicitWireName("identityServer")).isEqualTo("m.identity_server");
        assertThat(ModelJsonMapper.explicitWireName("matrixImageSize")).isEqualTo("matrix:image:size");
        assertThat(ModelJsonMapper.explicitWireName("ogImage")).isEqualTo("og:image");
        assertThat(ModelJsonMapper.explicitWireName("mFullyRead")).isEqualTo("m.fully_read");
        assertThat(ModelJsonMapper.explicitWireName("mRead")).isEqualTo("m.read");
        assertThat(ModelJsonMapper.explicitWireName("mReadPrivate")).isEqualTo("m.read.private");
        assertThat(ModelJsonMapper.explicitWireName("_default")).isEqualTo("default");
        assertThat(ModelJsonMapper.explicitWireName("other")).isNull();
    }

    @Test
    void coversCompleteWireNameMappingChecklist() {
        // camelCase to snake_case
        assertThat(ModelJsonMapper.toWireName("displayName")).isEqualTo("display_name");
        assertThat(ModelJsonMapper.toWireName("avatarUrl")).isEqualTo("avatar_url");
        assertThat(ModelJsonMapper.toWireName("originServerTs")).isEqualTo("origin_server_ts");
        // punctuated and prefixed names kept as-is
        assertThat(ModelJsonMapper.toWireName("m_room")).isEqualTo("m_room");
        assertThat(ModelJsonMapper.toWireName("userid")).isEqualTo("userid");
        assertThat(ModelJsonMapper.toWireName("sdpMLineIndex")).isEqualTo("sdpMLineIndex");
        // explicit exceptions
        assertThat(ModelJsonMapper.explicitWireName("homeServer")).isEqualTo("m.homeserver");
        assertThat(ModelJsonMapper.explicitWireName("identityServer")).isEqualTo("m.identity_server");
        assertThat(ModelJsonMapper.explicitWireName("matrixImageSize")).isEqualTo("matrix:image:size");
        assertThat(ModelJsonMapper.explicitWireName("ogImage")).isEqualTo("og:image");
        assertThat(ModelJsonMapper.explicitWireName("mFullyRead")).isEqualTo("m.fully_read");
        assertThat(ModelJsonMapper.explicitWireName("mRead")).isEqualTo("m.read");
        assertThat(ModelJsonMapper.explicitWireName("mReadPrivate")).isEqualTo("m.read.private");
        assertThat(ModelJsonMapper.explicitWireName("_default")).isEqualTo("default");
    }

    @Test
    void handlesDiscriminatorAndPrefixEventTypeCases() {
        // Discriminator-based dispatch is handled by EventMapperImpl; here we verify the mapper
        // converts the fallback records used for unknown discriminator values.
        Map<String, Object> unknownMessage = new LinkedHashMap<>();
        unknownMessage.put("msgtype", "com.example.unknown");
        unknownMessage.put("body", "hi");
        Object converted = ModelJsonMapper.fromJsonValue(unknownMessage, UnknownRoomMessage.class,
                (value, type) -> value);
        assertThat(converted).isInstanceOf(UnknownRoomMessage.class);
    }

    @Test
    void coversParameterizedSetMapRecordAndUnsupportedShapes() {
        BiFunction<Object, Type, Object> passthrough = (value, type) -> value;
        assertThat(ModelJsonMapper.fromJsonValue(List.of("a", "b"), setOfString(), passthrough))
                .isEqualTo(Set.of("a", "b"));
        assertThat(ModelJsonMapper.fromJsonValue(Map.of("k", 1), mapOfStringInteger(), passthrough))
                .isEqualTo(Map.of("k", 1));
        assertThat(ModelJsonMapper.fromJsonValue(Map.of("name", "x"), parameterizedRecord(), passthrough))
                .isEqualTo(new SinglePropertyFixture("x"));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelJsonMapper.fromJsonValue(Map.of(), optionalOfString(), passthrough));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelJsonMapper.fromJsonValue("x", customType(), passthrough));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> ModelJsonMapper.fromJsonValue("x", parameterizedRecord(), passthrough));
    }

    @Test
    void coversImmutableCopySetArrayAndInstanceBranches() {
        assertThat(ModelJsonMapper.fromJsonValue(List.of("a"), Set.class, (value, type) -> value))
                .isEqualTo(Set.of("a"));
        assertThat(ModelJsonMapper.fromJsonValue(List.of(1, 2), int[].class, (value, type) -> value))
                .isEqualTo(new int[] { 1, 2 });
        assertThat(ModelJsonMapper.fromJsonValue("text", String.class, (value, type) -> value)).isEqualTo("text");
        assertThat(ModelJsonMapper.fromJsonValue(List.of("x"), List.class, (value, type) -> value))
                .isEqualTo(List.of("x"));
        assertThat(ModelJsonMapper.fromJsonValue(Map.of("k", "v"), Map.class, (value, type) -> value))
                .isEqualTo(Map.of("k", "v"));
    }

    private static Type setOfString() {
        return new ParameterizedType() {
            @Override
            public Type[] getActualTypeArguments() {
                return new Type[] { String.class };
            }

            @Override
            public Type getRawType() {
                return java.util.Set.class;
            }

            @Override
            public Type getOwnerType() {
                return null;
            }
        };
    }

    private static Type mapOfStringInteger() {
        return new ParameterizedType() {
            @Override
            public Type[] getActualTypeArguments() {
                return new Type[] { String.class, Integer.class };
            }

            @Override
            public Type getRawType() {
                return Map.class;
            }

            @Override
            public Type getOwnerType() {
                return null;
            }
        };
    }

    private static Type parameterizedRecord() {
        return new ParameterizedType() {
            @Override
            public Type[] getActualTypeArguments() {
                return new Type[0];
            }

            @Override
            public Type getRawType() {
                return SinglePropertyFixture.class;
            }

            @Override
            public Type getOwnerType() {
                return null;
            }
        };
    }

    private static Type optionalOfString() {
        return new ParameterizedType() {
            @Override
            public Type[] getActualTypeArguments() {
                return new Type[] { String.class };
            }

            @Override
            public Type getRawType() {
                return Optional.class;
            }

            @Override
            public Type getOwnerType() {
                return null;
            }
        };
    }

    private static Type customType() {
        return new java.lang.reflect.Type() {
            @Override
            public String getTypeName() {
                return "custom-type";
            }
        };
    }

    @Test
    void buildsArraysOfGenericArrays() {
        Object result = ModelJsonMapper.fromJsonValue(List.of(List.of(List.of("one"))),
                new TypeRef<List<String>[][]>() {
                }.type(), (value, type) -> value);

        assertThat(result).isInstanceOf(List[][].class);
        assertThat(((List<?>[][]) result)[0][0]).isEqualTo(List.of("one"));
    }

    @Test
    void boundsIntegralConversionWithoutExpandingNumbers() {
        assertThat(ModelJsonMapper.exactInteger(new BigDecimal("0E+50000000"), 0, 10)).isEqualByComparingTo("0");
        BigDecimal fraction = new BigDecimal("1E-50000000");
        assertThatExceptionOfType(ArithmeticException.class)
                .isThrownBy(() -> ModelJsonMapper.exactInteger(fraction, null, null));
        BigDecimal huge = new BigDecimal("1E+50000000");
        assertThatIllegalArgumentException().isThrownBy(() -> ModelJsonMapper.exactInteger(huge, null, null));
    }
}
