package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.ServerAdminManagement;
import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.LockedBody;
import io.github.fherbreteau.matrix_client.core.internal.model.SuspendedBody;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.admin.WhoIsResponse;

class ServerAdminManagementImplTest extends ManagementTestSupport {
    private final UserId userId = new UserId("@alice:example.org");

    private ServerAdminManagementImpl management() {
        return new ServerAdminManagementImpl(BASE_URI, transport, codec, authentication);
    }

    @Test
    void getsAndChangesUserStatusAndGetsSessions() {
        codec.values.put(LockedBody.class, new LockedBody(true));
        codec.values.put(SuspendedBody.class, new SuspendedBody(false));
        WhoIsResponse whoIs = new WhoIsResponse(Map.of(), userId);
        codec.values.put(WhoIsResponse.class, whoIs);

        assertThat(management().isLocked(userId)).isTrue();
        management().setLocked(userId, false);
        assertThat(management().isSuspended(userId)).isFalse();
        management().setSuspended(userId, true);
        assertThat(management().getWhoIs(userId)).isEqualTo(whoIs);
        assertThat(transport.request.url().getRawPath())
                .isEqualTo("/_matrix/client/v3/admin/whois/%40alice%3Aexample.org");
    }

    @Test
    void mapsErrorsForReadAndWriteEndpoints() {
        failWithForbidden();
        ServerAdminManagement management = management();
        assertThatThrownBy(() -> management.isLocked(userId)).isInstanceOf(ForbiddenMatrixException.class);
        assertThatThrownBy(() -> management.setSuspended(userId, true)).isInstanceOf(ForbiddenMatrixException.class);
    }
}
