package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.profile.UserProfileResponse;

class ProfileManagementImplTest extends ManagementTestSupport {
    private final UserId userId = new UserId("@alice:example.org");

    private ProfileManagementImpl management() {
        return new ProfileManagementImpl(BASE_URI, transport, codec, authentication);
    }

    @Test
    void readsAndUpdatesProfileAndCustomKeys() {
        UserProfileResponse profile = new UserProfileResponse(null, "Alice", null, Map.of());
        codec.values.put(UserProfileResponse.class, profile);
        codec.values.put(Map.class, Map.of("custom", "value"));

        assertThat(management().getProfile(userId)).isEqualTo(profile);
        assertPath("/_matrix/client/v3/profile/%40alice%3Aexample.org");
        assertThat(management().getProfileKey(userId, "custom")).isEqualTo("value");
        management().setProfileKey(userId, "custom", "new value");
        management().deleteProfileKey(userId, "custom");
        assertPath("/_matrix/client/v3/profile/%40alice%3Aexample.org/custom");
        assertThatThrownBy(() -> management().getProfileKey(userId, null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void returnsNullForAbsentProfileKeyAndMapsFailures() {
        codec.values.put(Map.class, Map.of());
        assertThat(management().getProfileKey(userId, "missing")).isNull();
        failWithForbidden();
        assertThatThrownBy(() -> management().getProfile(userId)).isInstanceOf(ForbiddenMatrixException.class);
        assertThatThrownBy(() -> management().deleteProfileKey(userId, "key"))
                .isInstanceOf(ForbiddenMatrixException.class);
    }
}
