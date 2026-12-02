package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.space.SpaceHierarchyResponse;

class SpaceManagementImplTest extends ManagementTestSupport {
    @Test
    void queriesHierarchyWithOptionalPaginationAndFilters() {
        SpaceManagementImpl management = new SpaceManagementImpl(BASE_URI, transport, codec, authentication);
        SpaceHierarchyResponse hierarchy = new SpaceHierarchyResponse("next", List.of());
        codec.values.put(SpaceHierarchyResponse.class, hierarchy);

        assertThat(management.getHierarchy(new RoomId("!space:example.org"), "a b", 5, 2, true)).isEqualTo(hierarchy);
        assertThat(transport.request.url().getRawQuery()).contains("from=a%20b", "limit=5", "max_depth=2",
                "suggested_only=true");
        management.getHierarchy(new RoomId("!space:example.org"), null, null, null, null);
        assertThat(transport.request.url().getRawQuery()).isNull();
        assertThatThrownBy(() -> management.getHierarchy(null, null, null, null, null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void mapsServerFailures() {
        SpaceManagementImpl management = new SpaceManagementImpl(BASE_URI, transport, codec, authentication);
        failWithForbidden();
        RoomId roomId = new RoomId("!space:example.org");
        assertThatThrownBy(() -> {
            management.getHierarchy(roomId, null, null, null, null);
        }).isInstanceOf(ForbiddenMatrixException.class);
    }
}
