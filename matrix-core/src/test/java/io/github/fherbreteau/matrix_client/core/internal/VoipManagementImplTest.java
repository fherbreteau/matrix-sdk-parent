package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.model.voip.TurnServerResponse;

class VoipManagementImplTest extends ManagementTestSupport {
    @Test
    void getsTurnServer() {
        VoipManagementImpl management = new VoipManagementImpl(BASE_URI, transport, codec, authentication);
        TurnServerResponse turn = new TurnServerResponse("user", "password", List.of(URI.create("turn:example.org")),
                Duration.ofMinutes(1));
        codec.values.put(TurnServerResponse.class, turn);

        assertThat(management.getTurnServer()).isEqualTo(turn);
        assertPath("/_matrix/client/v3/voip/turnServer");
    }

    @Test
    void mapsServerFailures() {
        VoipManagementImpl management = new VoipManagementImpl(BASE_URI, transport, codec, authentication);
        failWithForbidden();
        assertThatThrownBy(management::getTurnServer).isInstanceOf(ForbiddenMatrixException.class);
    }
}
