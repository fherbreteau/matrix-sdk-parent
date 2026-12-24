package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.thirdparty.Protocol;

class ThirdPartyManagementImplTest extends ManagementTestSupport {
    private ThirdPartyManagementImpl management() {
        return new ThirdPartyManagementImpl(BASE_URI, transport, codec, authentication);
    }

    @Test
    void queriesProtocolsLocationsAndUsers() {
        Protocol protocol = new Protocol(List.of("field"), List.of("location"), URI.create("https://example.org/icon"),
                Map.of(), List.of());
        codec.values.put(Protocol.class, protocol);
        codec.values.put(Map.class, Map.of("irc", Map.of("user_fields", List.of("nick"))));
        codec.values.put(List.class, List.of());
        ThirdPartyManagementImpl management = management();

        assertThat(management.getProtocol("irc")).isEqualTo(protocol);
        assertThat(management.getProtocols()).containsKey("irc");
        assertThat(management.getLocations("irc", Map.of("nick", "alice bob"))).isEmpty();
        assertThat(transport.request.url().getRawQuery()).contains("fields%5Bnick%5D=alice%20bob");
        assertThat(management.getLocations(new RoomAlias("#alias:example.org"))).isEmpty();
        assertThat(transport.request.url().getRawQuery()).contains("alias=%23alias%3Aexample.org");
        assertThat(management.getUsers("irc", null)).isEmpty();
        assertThat(management.getUsers(new UserId("@alice:example.org"))).isEmpty();
        assertThat(transport.request.url().getRawQuery()).contains("userid=%40alice%3Aexample.org");
        assertThatThrownBy(() -> management.getProtocol(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void rejectsParameterizedLookupsWithClassOnlyCodec() {
        ThirdPartyManagementImpl management = new ThirdPartyManagementImpl(BASE_URI, transport, classOnlyCodec(),
                authentication);
        RoomAlias alias = new RoomAlias("#alias:example.org");
        UserId userId = new UserId("@alice:example.org");

        List<ThrowingCallable> lookups = List.of(management::getProtocols, () -> management.getLocations("irc", null),
                () -> management.getLocations(alias), () -> management.getUsers("irc", null),
                () -> management.getUsers(userId));

        assertThat(lookups).hasSize(5)
                .allSatisfy(lookup -> assertThatThrownBy(lookup).isInstanceOf(UnsupportedOperationException.class)
                        .hasMessage("This JsonCodec does not support parameterized target types"));
    }

    private static JsonCodec classOnlyCodec() {
        return new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                throw new AssertionError("Parameterized lookups must not decode the raw type " + type);
            }

            @Override
            public <T> String serialize(T value) {
                throw new AssertionError("Lookups must not serialize");
            }
        };
    }

    @Test
    void handlesProtocolAndLookupFailures() {
        ThirdPartyManagementImpl management = management();
        failWithForbidden();
        assertThatThrownBy(management::getProtocols).isInstanceOf(ForbiddenMatrixException.class);
        assertThatThrownBy(() -> management.getLocations("irc", null)).isInstanceOf(ForbiddenMatrixException.class);
    }
}
