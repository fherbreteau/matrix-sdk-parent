package io.github.fherbreteau.matrix_client.core.internal;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;

/** Authentication that can renew the access token refused by the homeserver. */
public interface RenewableAuthentication extends MatrixAuthentication {

    /**
     * Renews the credentials used by a refused request, once for concurrent callers.
     *
     * @return whether the request should be sent again with the current credentials
     */
    boolean refreshIfUnauthorized(Map<String, String> headers);

    /** Asynchronous variant of {@link #refreshIfUnauthorized(Map)}. The future may be shared between callers. */
    CompletableFuture<Boolean> refreshIfUnauthorizedAsync(Map<String, String> headers);

}
