package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncEncryptionManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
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
import io.github.fherbreteau.matrix_client.model.e2ee.SignatureUploadFailure;
import io.github.fherbreteau.matrix_client.model.e2ee.Signed;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.CreateKeyBackupVersionRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.KeyBackupData;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.KeyBackupVersionResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.RoomKeyBackup;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.RoomKeysUpdateResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.UpdateKeyBackupVersionRequest;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link EncryptionManagementImpl} without blocking. Thread-safe. */
final class AsyncEncryptionManagementImpl implements AsyncEncryptionManagement {

    private final EncryptionManagementImpl delegate;
    private final Transport transport;

    AsyncEncryptionManagementImpl(EncryptionManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<Map<KeyAlgorithm, Integer>> uploadKeys(KeysUploadRequest request) {
        return ApiCall.async(transport, () -> delegate.uploadKeysCall(request));
    }

    @Override
    public CompletableFuture<KeysQueryResponse> queryKeys(KeysQueryRequest request) {
        return ApiCall.async(transport, () -> delegate.queryKeysCall(request));
    }

    @Override
    public CompletableFuture<KeysClaimResponse> claimKeys(KeysClaimRequest request) {
        return ApiCall.async(transport, () -> delegate.claimKeysCall(request));
    }

    @Override
    public CompletableFuture<KeysChangesResponse> getKeyChanges(String from, String to) {
        return ApiCall.async(transport, () -> delegate.getKeyChangesCall(from, to));
    }

    @Override
    public CompletableFuture<Void> uploadCrossSigningKeys(CrossSigningKeysUploadRequest request) {
        return ApiCall.async(transport, () -> delegate.uploadCrossSigningKeysCall(request));
    }

    @Override
    public CompletableFuture<Map<UserId, Map<String, SignatureUploadFailure>>> uploadSignatures(
            Map<UserId, Map<String, Signed>> signatures) {
        return ApiCall.async(transport, () -> delegate.uploadSignaturesCall(signatures));
    }

    @Override
    public CompletableFuture<Void> sendToDevice(String eventType, String txnId,
            Map<UserId, Map<DeviceId, EventContent>> messages) {
        return ApiCall.async(transport, () -> delegate.sendToDeviceCall(eventType, txnId, messages));
    }

    @Override
    public CompletableFuture<KeyBackupVersionResponse> getKeyBackupVersion() {
        return ApiCall.async(transport, delegate::getKeyBackupVersionCall);
    }

    @Override
    public CompletableFuture<KeyBackupVersionResponse> getKeyBackupVersion(String version) {
        return ApiCall.async(transport, () -> delegate.getKeyBackupVersionCall(version));
    }

    @Override
    public CompletableFuture<String> createKeyBackupVersion(CreateKeyBackupVersionRequest request) {
        return ApiCall.async(transport, () -> delegate.createKeyBackupVersionCall(request));
    }

    @Override
    public CompletableFuture<KeyBackupVersionResponse> updateKeyBackupVersion(String version,
            UpdateKeyBackupVersionRequest request) {
        return ApiCall.async(transport, () -> delegate.updateKeyBackupVersionCall(version, request));
    }

    @Override
    public CompletableFuture<Void> deleteKeyBackupVersion(String version) {
        return ApiCall.async(transport, () -> delegate.deleteKeyBackupVersionCall(version));
    }

    @Override
    public CompletableFuture<Map<RoomId, RoomKeyBackup>> getRoomKeys(String version) {
        return ApiCall.async(transport, () -> delegate.getRoomKeysCall(version));
    }

    @Override
    public CompletableFuture<Map<String, KeyBackupData>> getRoomKeys(String version, RoomId roomId) {
        return ApiCall.async(transport, () -> delegate.getRoomKeysCall(version, roomId));
    }

    @Override
    public CompletableFuture<KeyBackupData> getRoomKey(String version, RoomId roomId, String sessionId) {
        return ApiCall.async(transport, () -> delegate.getRoomKeyCall(version, roomId, sessionId));
    }

    @Override
    public CompletableFuture<RoomKeysUpdateResponse> storeRoomKeys(String version, Map<RoomId, RoomKeyBackup> rooms) {
        return ApiCall.async(transport, () -> delegate.storeRoomKeysCall(version, rooms));
    }

    @Override
    public CompletableFuture<RoomKeysUpdateResponse> storeRoomKeys(String version, RoomId roomId,
            RoomKeyBackup roomKeys) {
        return ApiCall.async(transport, () -> delegate.storeRoomKeysCall(version, roomId, roomKeys));
    }

    @Override
    public CompletableFuture<RoomKeysUpdateResponse> storeRoomKey(String version, RoomId roomId, String sessionId,
            KeyBackupData roomKey) {
        return ApiCall.async(transport, () -> delegate.storeRoomKeyCall(version, roomId, sessionId, roomKey));
    }

    @Override
    public CompletableFuture<RoomKeysUpdateResponse> deleteRoomKeys(String version, String etag) {
        return ApiCall.async(transport, () -> delegate.deleteRoomKeysCall(version, etag));
    }

    @Override
    public CompletableFuture<RoomKeysUpdateResponse> deleteRoomKeys(String version, RoomId roomId, String etag) {
        return ApiCall.async(transport, () -> delegate.deleteRoomKeysCall(version, roomId, etag));
    }

    @Override
    public CompletableFuture<RoomKeysUpdateResponse> deleteRoomKey(String version, RoomId roomId, String sessionId,
            String etag) {
        return ApiCall.async(transport, () -> delegate.deleteRoomKeyCall(version, roomId, sessionId, etag));
    }
}
