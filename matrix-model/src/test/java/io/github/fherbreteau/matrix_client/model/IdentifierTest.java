package io.github.fherbreteau.matrix_client.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.Locale;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

class IdentifierTest {

    static Stream<String> invalidIdentifiers() {
        return Stream.of("", " ", "x", "@", "@user", "@user:", "!", "!room:", "#", "#room:", "$", "device id",
                "device:id");
    }

    @Test
    void identifierFactoriesAndStringRepresentationsPreserveValues() {
        assertThat(UserId.of("@alice:example.org").toString()).isEqualTo("@alice:example.org");
        assertThat(RoomId.of("!opaque-id").toString()).isEqualTo("!opaque-id");
        assertThat(RoomId.of("!opaque-id:example.org").toString()).isEqualTo("!opaque-id:example.org");
        assertThat(RoomAlias.of("#support:example.org").toString()).isEqualTo("#support:example.org");
        assertThat(RoomIdOrAlias.of("!opaque-id:example.org").value()).isEqualTo("!opaque-id:example.org");
        assertThat(RoomIdOrAlias.of("#support:example.org").value()).isEqualTo("#support:example.org");
        assertThat(EventId.of("$opaque-event-id").toString()).isEqualTo("$opaque-event-id");
        assertThat(DeviceId.of("DEVICE_1").toString()).isEqualTo("DEVICE_1");
    }

    @Test
    void invalidUserIdentifiersAreRejected() {
        for (String value : invalidIdentifiers().toList()) {
            assertThatIllegalArgumentException().isThrownBy(() -> new UserId(value));
        }
    }

    @Test
    void individualIdentifierRulesRejectInvalidForms() {
        assertThatIllegalArgumentException().isThrownBy(() -> new RoomId(":server"));
        assertThatIllegalArgumentException().isThrownBy(() -> new RoomAlias("#room"));
        assertThatIllegalArgumentException().isThrownBy(() -> new RoomIdOrAlias("$room:server"));
        assertThatIllegalArgumentException().isThrownBy(() -> new EventId("event"));
        assertThatIllegalArgumentException().isThrownBy(() -> new DeviceId("device:id"));
        assertThatIllegalArgumentException().isThrownBy(() -> new DeviceId("device id"));
    }

    @Test
    void enumsUseProtocolValuesIndependentOfDefaultLocale() {
        Locale previousLocale = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertThat(Membership.INVITE.toString()).isEqualTo("invite");
            assertThat(Membership.JOIN.toString()).isEqualTo("join");
            assertThat(Membership.KNOCK.toString()).isEqualTo("knock");
            assertThat(Membership.LEAVE.toString()).isEqualTo("leave");
            assertThat(Membership.BAN.toString()).isEqualTo("ban");
            assertThat(io.github.fherbreteau.matrix_client.model.events.EventFormat.CONTENT.toString())
                    .isEqualTo("content");
            assertThat(io.github.fherbreteau.matrix_client.model.events.EventFormat.EVENT.toString())
                    .isEqualTo("event");
        } finally {
            Locale.setDefault(previousLocale);
        }
    }
}
