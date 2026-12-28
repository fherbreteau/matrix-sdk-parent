package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Who the requests of a client act as, fixed at its creation. A regular client is identified by its access token alone.
 *
 * @param applicationService whether the client belongs to an application service
 * @param userId             the asserted virtual user, or {@code null}
 * @param deviceId           the asserted device, or {@code null}
 */
record RequestIdentity(boolean applicationService, UserId userId, DeviceId deviceId) {

    static final RequestIdentity REGULAR = new RequestIdentity(false, null, null);

    static final RequestIdentity SENDER = new RequestIdentity(true, null, null);

    static RequestIdentity virtualUser(UserId userId, DeviceId deviceId) {
        return new RequestIdentity(true, userId, deviceId);
    }

    boolean isSender() {
        return applicationService && userId == null;
    }
}
