package io.github.fherbreteau.matrix_client.core.async;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.AccountManagement;
import io.github.fherbreteau.matrix_client.core.DeviceManagement;
import io.github.fherbreteau.matrix_client.core.EncryptionManagement;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MediaManagement;
import io.github.fherbreteau.matrix_client.core.MessageSearchManagement;
import io.github.fherbreteau.matrix_client.core.PresenceManagement;
import io.github.fherbreteau.matrix_client.core.ProfileManagement;
import io.github.fherbreteau.matrix_client.core.PushManagement;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.ServerAdminManagement;
import io.github.fherbreteau.matrix_client.core.SpaceManagement;
import io.github.fherbreteau.matrix_client.core.Synchronizer;
import io.github.fherbreteau.matrix_client.core.ThirdPartyManagement;
import io.github.fherbreteau.matrix_client.core.UserDataManagement;
import io.github.fherbreteau.matrix_client.core.UserDirectoryManagement;
import io.github.fherbreteau.matrix_client.core.UserManagement;
import io.github.fherbreteau.matrix_client.core.VoipManagement;
import io.github.fherbreteau.matrix_client.core.appservice.ApplicationService;

/** The blocking interfaces and their asynchronous views. A new management interface is added here. */
final class Surfaces {

    private Surfaces() {
    }

    static Map<Class<?>, Class<?>> pairs() {
        Map<Class<?>, Class<?>> pairs = new LinkedHashMap<>();
        pairs.put(MatrixClient.class, AsyncMatrixClient.class);
        pairs.put(ApplicationService.class, AsyncApplicationService.class);
        pairs.put(RoomManagement.class, AsyncRoomManagement.class);
        pairs.put(UserManagement.class, AsyncUserManagement.class);
        pairs.put(UserDirectoryManagement.class, AsyncUserDirectoryManagement.class);
        pairs.put(UserDataManagement.class, AsyncUserDataManagement.class);
        pairs.put(AccountManagement.class, AsyncAccountManagement.class);
        pairs.put(DeviceManagement.class, AsyncDeviceManagement.class);
        pairs.put(EncryptionManagement.class, AsyncEncryptionManagement.class);
        pairs.put(MessageSearchManagement.class, AsyncMessageSearchManagement.class);
        pairs.put(SpaceManagement.class, AsyncSpaceManagement.class);
        pairs.put(ProfileManagement.class, AsyncProfileManagement.class);
        pairs.put(PresenceManagement.class, AsyncPresenceManagement.class);
        pairs.put(PushManagement.class, AsyncPushManagement.class);
        pairs.put(ThirdPartyManagement.class, AsyncThirdPartyManagement.class);
        pairs.put(ServerAdminManagement.class, AsyncServerAdminManagement.class);
        pairs.put(VoipManagement.class, AsyncVoipManagement.class);
        pairs.put(MediaManagement.class, AsyncMediaManagement.class);
        pairs.put(Synchronizer.class, AsyncSynchronizer.class);
        return pairs;
    }

    /** Tells whether the method returns another view of the SDK without any request. */
    static boolean isAccessor(Method method) {
        Class<?> declaring = method.getDeclaringClass();
        Class<?> result = method.getReturnType();
        if (declaring == MatrixClient.class) {
            return result.getSimpleName().endsWith("Management") && method.getName().endsWith("Management")
                    || method.getName().equals("syncClient") || method.getName().equals("getRoomById");
        }
        return declaring == ApplicationService.class
                && (method.getName().equals("senderClient") || method.getName().equals("client"));
    }
}
