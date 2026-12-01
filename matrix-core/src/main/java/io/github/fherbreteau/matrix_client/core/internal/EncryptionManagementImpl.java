package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.EncryptionManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.KeyBackupVersionCreatedResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.KeysClaimBody;
import io.github.fherbreteau.matrix_client.core.internal.model.KeysQueryBody;
import io.github.fherbreteau.matrix_client.core.internal.model.KeysUploadResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.SignaturesUploadResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.ToDeviceRequest;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.e2ee.CrossSigningKeysUploadRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyAlgorithm;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysChangesResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysClaimRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysClaimResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysQueryRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysQueryResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysUploadRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.CreateKeyBackupVersionRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.KeyBackupData;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.KeyBackupVersionResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.RoomKeyBackup;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.RoomKeysUpdateResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.UpdateKeyBackupVersionRequest;

public class EncryptionManagementImpl implements EncryptionManagement {

    private final URI baseUri;
    private final HttpTransport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public EncryptionManagementImpl(URI baseUri, HttpTransport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this.baseUri = Objects.requireNonNull(baseUri);
        this.transport = Objects.requireNonNull(transport);
        this.codec = Objects.requireNonNull(codec);
        this.authentication = Objects.requireNonNull(authentication);
        handler = new ErrorHandler(codec);
    }

    @Override
    public Map<String, Object> getKeyUploadStatus() {
        URI uri = uri("/_matrix/client/v3/keys/upload");
        HttpResponse response = transport.get(uri, headers());
        if (response.isSuccess()) {
            return deserializeMap(response.body());
        }
        throw handler.handleException(response);
    }

    @Override
    public Map<KeyAlgorithm, Integer> uploadKeys(KeysUploadRequest request) {
        URI uri = uri("/_matrix/client/v3/keys/upload");
        HttpResponse response = transport.post(uri, headers(), codec.serialize(Objects.requireNonNull(request)));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), KeysUploadResponse.class).oneTimeKeyCounts();
        }
        throw handler.handleException(response);
    }

    @Override
    public KeysQueryResponse queryKeys(KeysQueryRequest request) {
        Objects.requireNonNull(request);
        URI uri = uri("/_matrix/client/v3/keys/query");
        KeysQueryBody body = new KeysQueryBody(request.deviceKeys(), timeoutMillis(request.timeout()));
        HttpResponse response = transport.post(uri, headers(), codec.serialize(body));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), KeysQueryResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public KeysClaimResponse claimKeys(KeysClaimRequest request) {
        Objects.requireNonNull(request);
        URI uri = uri("/_matrix/client/v3/keys/claim");
        KeysClaimBody body = new KeysClaimBody(request.oneTimeKeys(), timeoutMillis(request.timeout()));
        HttpResponse response = transport.post(uri, headers(), codec.serialize(body));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), KeysClaimResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public KeysChangesResponse getKeyChanges(String from, String to) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/keys/changes").queryParam("from",
                Objects.requireNonNull(from));
        if (to != null) {
            builder.queryParam("to", to);
        }
        URI uri = builder.build();
        HttpResponse response = transport.get(uri, headers());
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), KeysChangesResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public void uploadCrossSigningKeys(CrossSigningKeysUploadRequest request) {
        URI uri = uri("/_matrix/client/v3/keys/device_signing/upload");
        HttpResponse response = transport.post(uri, headers(), codec.serialize(Objects.requireNonNull(request)));
        if (!response.isSuccess()) {
            throw handler.handleUIAException(response);
        }
    }

    @Override
    public Map<UserId, Map<String, Map<String, Object>>> uploadSignatures(Map<UserId, Map<String, Object>> signatures) {
        URI uri = uri("/_matrix/client/v3/keys/signatures/upload");
        HttpResponse response = transport.post(uri, headers(), codec.serialize(Objects.requireNonNull(signatures)));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), SignaturesUploadResponse.class).failures();
        }
        throw handler.handleException(response);
    }

    @Override
    public void sendToDevice(String eventType, String txnId, Map<UserId, Map<DeviceId, Map<String, Object>>> messages) {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/sendToDevice/{eventType}/{txnId}",
                Objects.requireNonNull(eventType), Objects.requireNonNull(txnId)).build();
        HttpResponse response = transport.put(uri, headers(),
                codec.serialize(new ToDeviceRequest(Objects.requireNonNull(messages))));
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
    }

    @Override
    public KeyBackupVersionResponse getKeyBackupVersion() {
        URI uri = uri("/_matrix/client/v3/room_keys/version");
        HttpResponse response = transport.get(uri, headers());
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), KeyBackupVersionResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public KeyBackupVersionResponse getKeyBackupVersion(String version) {
        URI uri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/room_keys/version/{version}", Objects.requireNonNull(version)).build();
        HttpResponse response = transport.get(uri, headers());
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), KeyBackupVersionResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public String createKeyBackupVersion(CreateKeyBackupVersionRequest request) {
        URI uri = uri("/_matrix/client/v3/room_keys/version");
        HttpResponse response = transport.post(uri, headers(), codec.serialize(Objects.requireNonNull(request)));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), KeyBackupVersionCreatedResponse.class).version();
        }
        throw handler.handleException(response);
    }

    @Override
    public KeyBackupVersionResponse updateKeyBackupVersion(String version, UpdateKeyBackupVersionRequest request) {
        URI uri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/room_keys/version/{version}", Objects.requireNonNull(version)).build();
        HttpResponse response = transport.put(uri, headers(), codec.serialize(Objects.requireNonNull(request)));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), KeyBackupVersionResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public void deleteKeyBackupVersion(String version) {
        URI uri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/room_keys/version/{version}", Objects.requireNonNull(version)).build();
        HttpResponse response = transport.delete(uri, headers());
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
    }

    @Override
    public Map<String, Object> getRoomKeys(String version) {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/room_keys/keys")
                .queryParam("version", Objects.requireNonNull(version)).build();
        HttpResponse response = transport.get(uri, headers());
        if (response.isSuccess()) {
            return deserializeMap(response.body());
        }
        throw handler.handleException(response);
    }

    @Override
    public Map<String, Object> getRoomKeys(String version, RoomId roomId) {
        URI uri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/room_keys/keys/{roomId}", Objects.requireNonNull(roomId))
                .queryParam("version", Objects.requireNonNull(version)).build();
        HttpResponse response = transport.get(uri, headers());
        if (response.isSuccess()) {
            return deserializeMap(response.body());
        }
        throw handler.handleException(response);
    }

    @Override
    public Map<String, Object> getRoomKey(String version, RoomId roomId, String sessionId) {
        URI uri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/room_keys/keys/{roomId}/{sessionId}", Objects.requireNonNull(roomId),
                        Objects.requireNonNull(sessionId))
                .queryParam("version", Objects.requireNonNull(version)).build();
        HttpResponse response = transport.get(uri, headers());
        if (response.isSuccess()) {
            return deserializeMap(response.body());
        }
        throw handler.handleException(response);
    }

    @Override
    public RoomKeysUpdateResponse storeRoomKeys(String version, Map<RoomId, RoomKeyBackup> rooms) {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/room_keys/keys")
                .queryParam("version", Objects.requireNonNull(version)).build();
        String body = codec.serialize(Objects.requireNonNull(rooms));
        HttpResponse response = transport.put(uri, headers(), body);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), RoomKeysUpdateResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public RoomKeysUpdateResponse storeRoomKeys(String version, RoomId roomId, RoomKeyBackup roomKeys) {
        URI uri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/room_keys/keys/{roomId}", Objects.requireNonNull(roomId))
                .queryParam("version", Objects.requireNonNull(version)).build();
        HttpResponse response = transport.put(uri, headers(), codec.serialize(Objects.requireNonNull(roomKeys)));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), RoomKeysUpdateResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public RoomKeysUpdateResponse storeRoomKey(String version, RoomId roomId, String sessionId, KeyBackupData roomKey) {
        URI uri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/room_keys/keys/{roomId}/{sessionId}", Objects.requireNonNull(roomId),
                        Objects.requireNonNull(sessionId))
                .queryParam("version", Objects.requireNonNull(version)).build();
        HttpResponse response = transport.put(uri, headers(), codec.serialize(Objects.requireNonNull(roomKey)));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), RoomKeysUpdateResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public RoomKeysUpdateResponse deleteRoomKeys(String version, String etag) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/room_keys/keys")
                .queryParam("version", Objects.requireNonNull(version));
        if (etag != null) {
            builder.queryParam("etag", etag);
        }
        HttpResponse response = transport.delete(builder.build(), headers());
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), RoomKeysUpdateResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public RoomKeysUpdateResponse deleteRoomKeys(String version, RoomId roomId, String etag) {
        UriBuilder builder = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/room_keys/keys/{roomId}", Objects.requireNonNull(roomId))
                .queryParam("version", Objects.requireNonNull(version));
        if (etag != null) {
            builder.queryParam("etag", etag);
        }
        HttpResponse response = transport.delete(builder.build(), headers());
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), RoomKeysUpdateResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public RoomKeysUpdateResponse deleteRoomKey(String version, RoomId roomId, String sessionId, String etag) {
        UriBuilder builder = UriBuilder
                .fromBase(baseUri).path("/_matrix/client/v3/room_keys/keys/{roomId}/{sessionId}",
                        Objects.requireNonNull(roomId), Objects.requireNonNull(sessionId))
                .queryParam("version", Objects.requireNonNull(version));
        if (etag != null) {
            builder.queryParam("etag", etag);
        }
        HttpResponse response = transport.delete(builder.build(), headers());
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), RoomKeysUpdateResponse.class);
        }
        throw handler.handleException(response);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> deserializeMap(String body) {
        return codec.deserialize(body, Map.class);
    }

    private URI uri(String path) {
        return UriBuilder.fromBase(baseUri).path(path).build();
    }

    private Map<String, String> headers() {
        return authentication.buildAuthenticationHeaders(true);
    }

    private static Long timeoutMillis(Duration timeout) {
        return timeout == null ? null : timeout.toMillis();
    }
}
