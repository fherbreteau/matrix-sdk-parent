package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.FilterIdBody;
import io.github.fherbreteau.matrix_client.model.filter.Filter;
import io.github.fherbreteau.matrix_client.model.presence.Presence;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse;

class SynchronizerImplTest extends ManagementTestSupport {
    private SynchronizerImpl synchronizer() {
        return new SynchronizerImpl(BASE_URI, transport, codec, authentication);
    }

    @Test
    void sendsImmediateAndAsyncSyncWithOptionalQueryParameters() {
        SyncResponse sync = new SyncResponse(null, null, null, null, "next", null, null, null);
        codec.values.put(SyncResponse.class, sync);
        SynchronizerImpl synchronizer = synchronizer();

        assertThat(synchronizer.syncImmediate("filter id", true, Presence.ONLINE, "since", false)).isEqualTo(sync);
        assertThat(transport.request.url().getRawQuery()).contains("filter=filter%20id", "full_state=true",
                "presence=ONLINE", "since=since", "use_state_after=false", "timeout=0");
        assertThat(synchronizer.sync(null, null, null, null, 250, null).join()).isEqualTo(sync);
        assertThat(transport.request.url().getRawQuery()).isEqualTo("timeout=250");
    }

    @Test
    void registersAndGetsFilters() {
        Filter filter = new Filter(null, null, Filter.EventFormat.CLIENT, null, null);
        codec.values.put(FilterIdBody.class, new FilterIdBody("filter-id"));
        codec.values.put(Filter.class, filter);
        SynchronizerImpl synchronizer = synchronizer();

        assertThat(synchronizer.registerFilter(filter)).isEqualTo("filter-id");
        assertThat(transport.request.url().getRawPath()).endsWith("/user/%40alice%3Aexample.org/filter");
        assertThat(synchronizer.getFilter("filter-id")).isEqualTo(filter);
        assertThat(transport.request.url().getRawPath()).endsWith("/user/%40alice%3Aexample.org/filter/filter-id");
    }

    @Test
    void mapsSyncAndFilterErrorsSynchronouslyAndAsynchronously() {
        SynchronizerImpl synchronizer = synchronizer();
        failWithForbidden();
        assertThatThrownBy(() -> synchronizer.syncImmediate(null, null, null, null, null))
                .isInstanceOf(ForbiddenMatrixException.class);
        assertThatThrownBy(() -> synchronizer.sync(null, null, null, null, 1, null).join())
                .hasCauseInstanceOf(ForbiddenMatrixException.class);
        assertThatThrownBy(() -> synchronizer.getFilter("id")).isInstanceOf(ForbiddenMatrixException.class);
    }
}
