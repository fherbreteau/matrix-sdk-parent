package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.presence.Presence;
import io.github.fherbreteau.matrix_client.model.presence.PresenceResponse;
import io.github.fherbreteau.matrix_client.model.presence.SetPresenceRequest;

class PresenceManagementImplTest extends ManagementTestSupport {
    @Test
    void getsAndSetsPresence() {
        PresenceManagementImpl management = new PresenceManagementImpl(BASE_URI, transport, codec, authentication);
        PresenceResponse presence = new PresenceResponse(Presence.ONLINE, Duration.ZERO, "here", true);
        codec.values.put(PresenceResponse.class, presence);

        assertThat(management.getPresence(new UserId("@alice:example.org"))).isEqualTo(presence);
        assertPath("/_matrix/client/v3/presence/%40alice%3Aexample.org/status");
        management.setPresence(new UserId("@alice:example.org"), new SetPresenceRequest(Presence.ONLINE, "here"));
        assertThat(transport.request.body()).isEqualTo("{}");
        SetPresenceRequest request = new SetPresenceRequest(Presence.OFFLINE, null);
        assertThatThrownBy(() -> {
            management.setPresence(null, request);
        }).isInstanceOf(NullPointerException.class);
    }

    @Test
    void mapsServerErrors() {
        PresenceManagementImpl management = new PresenceManagementImpl(BASE_URI, transport, codec, authentication);
        failWithForbidden();
        UserId userId = new UserId("@alice:example.org");
        assertThatThrownBy(() -> {
            management.getPresence(userId);
        }).isInstanceOf(ForbiddenMatrixException.class);
        SetPresenceRequest request = new SetPresenceRequest(Presence.OFFLINE, null);
        assertThatThrownBy(() -> {
            management.setPresence(userId, request);
        }).isInstanceOf(ForbiddenMatrixException.class);
    }
}
