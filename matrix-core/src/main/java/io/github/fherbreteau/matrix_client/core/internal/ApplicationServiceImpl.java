package io.github.fherbreteau.matrix_client.core.internal;

import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.appservice.ApplicationService;
import io.github.fherbreteau.matrix_client.core.async.AsyncApplicationService;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.AppservicePingRequest;
import io.github.fherbreteau.matrix_client.core.internal.model.AppservicePingResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.VisibilityBody;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.account.RegisterRequest;
import io.github.fherbreteau.matrix_client.model.account.RegisterResponse;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest.UserIdentifier;
import io.github.fherbreteau.matrix_client.model.room.Visibility;

public class ApplicationServiceImpl implements ApplicationService {

    private static final String LOGIN_TYPE = "m.login.application_service";

    private final MatrixContext context;
    private final String asToken;
    private final boolean ownsTransport;
    private final JsonCodec codec;
    private final Transport transport;
    private final Map<String, String> headers;
    private final ErrorHandler handler;
    private final MatrixClient sender;
    private final VirtualUserVersions virtualUserVersions;

    public ApplicationServiceImpl(URI baseUri, boolean discover, JsonCodec codec, Transport transport, String asToken,
            boolean ownsTransport) {
        this.context = MatrixContext.create(baseUri, discover, codec, transport);
        this.asToken = asToken;
        this.ownsTransport = ownsTransport;
        this.codec = codec;
        this.transport = transport;
        this.headers = Map.of("Authorization", "Bearer " + asToken);
        this.handler = new ErrorHandler(codec);
        context.compatibility().refresh(asToken);
        this.virtualUserVersions = new VirtualUserVersions(context, asToken);
        this.sender = MatrixClientImpl.applicationServiceClient(context, asToken, RequestIdentity.SENDER);
    }

    @Override
    public MatrixClient senderClient() {
        return sender;
    }

    @Override
    public MatrixClient client(UserId userId) {
        requireNonNull(userId);
        return virtualUserClient(userId, null);
    }

    @Override
    public MatrixClient client(UserId userId, DeviceId deviceId) {
        requireNonNull(userId);
        requireNonNull(deviceId);
        context.compatibility().checkParameter(ServerFeature.DEVICE_MASQUERADING, "device_id");
        return virtualUserClient(userId, deviceId);
    }

    private MatrixClient virtualUserClient(UserId userId, DeviceId deviceId) {
        MatrixContext own = context
                .withCompatibility(ServerCompatibility.supplied(() -> virtualUserVersions.of(userId)));
        return MatrixClientImpl.applicationServiceClient(own, asToken, RequestIdentity.virtualUser(userId, deviceId));
    }

    @Override
    public MatrixClient login(UserId userId, DeviceId deviceId, String initialDeviceDisplayName) {
        return MatrixClientImpl.applicationServiceLogin(context, asToken,
                loginRequest(userId, deviceId, initialDeviceDisplayName));
    }

    CompletableFuture<MatrixClientImpl> loginAsync(UserId userId, DeviceId deviceId, String initialDeviceDisplayName) {
        return MatrixClientImpl.applicationServiceLoginAsync(context, asToken,
                loginRequest(userId, deviceId, initialDeviceDisplayName));
    }

    private static LoginRequest loginRequest(UserId userId, DeviceId deviceId, String initialDeviceDisplayName) {
        requireNonNull(userId);
        return new LoginRequest(LoginRequest.APPLICATION_SERVICE, new UserIdentifier(userId.value()), null, null, true,
                deviceId, initialDeviceDisplayName);
    }

    @Override
    public AsyncApplicationService async() {
        return new AsyncApplicationServiceImpl(this, transport);
    }

    @Override
    public UserId registerUser(String localpart) {
        return registerUserCall(localpart).execute(transport);
    }

    ApiCall<UserId> registerUserCall(String localpart) {
        requireNonNull(localpart);
        URI uri = UriBuilder.fromBase(context.baseUri()).path("/_matrix/client/v3/register").build();
        String body = codec.serialize(new RegisterRequest(null, null, true, null, null, null, LOGIN_TYPE, localpart));
        return ApiCall.post(uri, headers, body, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), RegisterResponse.class).userId();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public Duration ping(String appserviceId, String transactionId) {
        return pingCall(appserviceId, transactionId).execute(transport);
    }

    ApiCall<Duration> pingCall(String appserviceId, String transactionId) {
        requireNonNull(appserviceId);
        URI uri = UriBuilder.fromBase(context.baseUri())
                .path("/_matrix/client/v1/appservice/{appserviceId}/ping", appserviceId).build();
        String body = transactionId == null ? "{}" : codec.serialize(new AppservicePingRequest(transactionId));
        return ApiCall.post(uri, headers, body, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), AppservicePingResponse.class).durationMs();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void publishRoom(String networkId, RoomId roomId, Visibility visibility) {
        publishRoomCall(networkId, roomId, visibility).execute(transport);
    }

    ApiCall<Void> publishRoomCall(String networkId, RoomId roomId, Visibility visibility) {
        requireNonNull(networkId);
        requireNonNull(roomId);
        requireNonNull(visibility);
        URI uri = UriBuilder.fromBase(context.baseUri())
                .path("/_matrix/client/v3/directory/list/appservice/{networkId}/{roomId}", networkId, roomId).build();
        return ApiCall.put(uri, headers, codec.serialize(new VisibilityBody(visibility)), response -> {
            if (!response.isSuccess()) {
                throw handler.handleException(response);
            }
            return null;
        });
    }

    @Override
    public void close() {
        if (transport instanceof RetryingTransport retrying) {
            retrying.stop();
        }
        if (ownsTransport) {
            transport.close();
        }
    }
}
