package io.github.fherbreteau.matrix_client.core;

import io.github.fherbreteau.matrix_client.model.filter.Filter;
import io.github.fherbreteau.matrix_client.model.presence.Presence;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse;

/**
 * Synchronizer
 */
public interface Synchronizer {

    SyncResponse sync(String filter, boolean fullState, Presence presence, String since, int timeout,
            boolean useStateAfter);

    String registerFilter(Filter filter);

    Filter getFilter(String filderId);
}
