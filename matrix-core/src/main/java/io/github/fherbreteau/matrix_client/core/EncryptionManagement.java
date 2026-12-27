package io.github.fherbreteau.matrix_client.core;

import java.util.Map;

import io.github.fherbreteau.matrix_client.core.exception.AdditionalAuthenticationRequiredMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RateLimitMatrixException;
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

/**
 * Provides Client-Server operations for end-to-end encryption keys and server-side key backups.
 *
 * <p>
 * All operations require an access token. Homeserver and transport failures are reported as {@link MatrixException};
 * rate-limited responses use {@link RateLimitMatrixException}. Cross-signing upload can also require user-interactive
 * authentication.
 */
public interface EncryptionManagement {

    /**
     * Publishes device identity, one-time, and fallback keys.
     *
     * @param request key material to publish
     * @return the number of unclaimed one-time keys held by the homeserver, keyed by key algorithm
     * @throws NullPointerException if {@code request} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysupload POST
     *       /_matrix/client/v3/keys/upload
     */
    Map<KeyAlgorithm, Integer> uploadKeys(KeysUploadRequest request);

    /**
     * Queries device and cross-signing keys for users.
     *
     * @param request user and device identifiers to query, with an optional remote-server timeout
     * @return queried key data and any remote-server failures
     * @throws NullPointerException if {@code request} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysquery POST
     *       /_matrix/client/v3/keys/query
     */
    KeysQueryResponse queryKeys(KeysQueryRequest request);

    /**
     * Claims one-time or fallback keys for devices.
     *
     * @param request user, device, and key-algorithm requirements, with an optional remote-server timeout
     * @return keys claimed by the homeserver and any remote-server failures
     * @throws NullPointerException if {@code request} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysclaim POST
     *       /_matrix/client/v3/keys/claim
     */
    KeysClaimResponse claimKeys(KeysClaimRequest request);

    /**
     * Finds users whose device keys changed between two synchronization positions.
     *
     * @param from earlier synchronization token
     * @param to   optional later synchronization token; {@code null} lets the homeserver use its current position
     * @return changed users and users who may have left all shared encrypted rooms
     * @throws NullPointerException if {@code from} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3keyschanges GET
     *       /_matrix/client/v3/keys/changes
     */
    KeysChangesResponse getKeyChanges(String from, String to);

    /**
     * Uploads the authenticated user's cross-signing keys.
     *
     * @param request cross-signing keys and signatures
     * @throws NullPointerException                            if {@code request} is {@code null}
     * @throws AdditionalAuthenticationRequiredMatrixException if the homeserver requires another user-interactive
     *                                                             authentication stage
     * @throws MatrixException                                 if the homeserver rejects the authenticated request,
     *                                                             including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keysdevice_signingupload POST
     *       /_matrix/client/v3/keys/device_signing/upload
     */
    void uploadCrossSigningKeys(CrossSigningKeysUploadRequest request);

    /**
     * Uploads signatures for users' keys.
     *
     * @param signatures signed key objects, indexed by user ID and then by device ID for device keys, or by public key
     *                       for cross-signing keys; each object holds the new signatures
     * @return the failures reported by the homeserver, indexed like {@code signatures}; empty if there are none
     * @throws NullPointerException if {@code signatures} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3keyssignaturesupload POST
     *       /_matrix/client/v3/keys/signatures/upload
     */
    Map<UserId, Map<String, SignatureUploadFailure>> uploadSignatures(Map<UserId, Map<String, Signed>> signatures);

    /**
     * Sends device-to-device events to selected users and devices.
     *
     * @param eventType event type to send
     * @param txnId     transaction identifier used to make this request idempotent
     * @param messages  event content indexed by recipient user ID and device ID; the device ID {@code *} targets all
     *                      the devices of the user
     * @throws NullPointerException     if any parameter or content is {@code null}
     * @throws IllegalArgumentException if a content is not of type {@code eventType}; no request is sent
     * @throws MatrixException          if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3sendtodeviceeventtypetxnid PUT
     *       /_matrix/client/v3/sendToDevice/{eventType}/{txnId}
     */
    void sendToDevice(String eventType, String txnId, Map<UserId, Map<DeviceId, EventContent>> messages);

    /**
     * Retrieves metadata for the current key backup version.
     *
     * @return current backup metadata
     * @throws MatrixException if no current backup exists or the homeserver rejects the authenticated request,
     *                             including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3room_keysversion GET
     *       /_matrix/client/v3/room_keys/version
     */
    KeyBackupVersionResponse getKeyBackupVersion();

    /**
     * Retrieves metadata for a specified key backup version.
     *
     * @param version opaque backup version identifier
     * @return metadata for that backup version
     * @throws NullPointerException if {@code version} is {@code null}
     * @throws MatrixException      if the version is unknown or the homeserver rejects the authenticated request,
     *                                  including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3room_keysversionversion GET
     *       /_matrix/client/v3/room_keys/version/{version}
     */
    KeyBackupVersionResponse getKeyBackupVersion(String version);

    /**
     * Creates a key backup and returns its version identifier.
     *
     * @param request backup algorithm and authentication data
     * @return opaque version identifier assigned by the homeserver
     * @throws NullPointerException if {@code request} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3room_keysversion POST
     *       /_matrix/client/v3/room_keys/version
     */
    String createKeyBackupVersion(CreateKeyBackupVersionRequest request);

    /**
     * Updates authentication data for a key backup version.
     *
     * @param version opaque backup version identifier
     * @param request updated backup algorithm and authentication data
     * @return the updated backup metadata
     * @throws NullPointerException if {@code version} or {@code request} is {@code null}
     * @throws MatrixException      if the version is unknown, the request conflicts with the existing backup, or the
     *                                  homeserver rejects it, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3room_keysversionversion PUT
     *       /_matrix/client/v3/room_keys/version/{version}
     */
    KeyBackupVersionResponse updateKeyBackupVersion(String version, UpdateKeyBackupVersionRequest request);

    /**
     * Deletes a key backup version and its stored keys.
     *
     * @param version opaque backup version identifier
     * @throws NullPointerException if {@code version} is {@code null}
     * @throws MatrixException      if the version is unknown or the homeserver rejects the authenticated request,
     *                                  including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3room_keysversionversion DELETE
     *       /_matrix/client/v3/room_keys/version/{version}
     */
    void deleteKeyBackupVersion(String version);

    /**
     * Retrieves all backed-up room keys for a backup version as an untyped JSON object.
     *
     * @param version backup version identifier
     * @return a map of room IDs to their room key backup
     * @throws NullPointerException if {@code version} is {@code null}
     * @throws MatrixException      if the backup is unknown or the homeserver rejects the authenticated request,
     *                                  including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3room_keyskeys GET
     *       /_matrix/client/v3/room_keys/keys
     */
    Map<RoomId, RoomKeyBackup> getRoomKeys(String version);

    /**
     * Retrieves all backed-up keys for one room as an untyped JSON object.
     *
     * @param version backup version identifier
     * @param roomId  room whose keys to retrieve
     * @return a map of session IDs to key backup data
     * @throws NullPointerException if {@code version} or {@code roomId} is {@code null}
     * @throws MatrixException      if the backup is unknown or the homeserver rejects the authenticated request,
     *                                  including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3room_keyskeysroomid GET
     *       /_matrix/client/v3/room_keys/keys/{roomId}
     */
    Map<String, KeyBackupData> getRoomKeys(String version, RoomId roomId);

    /**
     * Retrieves a single backed-up room key as an untyped JSON object.
     *
     * @param version   backup version identifier
     * @param roomId    room containing the key
     * @param sessionId Megolm session identifier
     * @return key backup data
     * @throws NullPointerException if any parameter is {@code null}
     * @throws MatrixException      if the backup or key is unknown or the homeserver rejects the authenticated request,
     *                                  including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3room_keyskeysroomidsessionid GET
     *       /_matrix/client/v3/room_keys/keys/{roomId}/{sessionId}
     */
    KeyBackupData getRoomKey(String version, RoomId roomId, String sessionId);

    /**
     * Stores backed-up keys for multiple rooms.
     *
     * @param version backup version identifier
     * @param rooms   room IDs mapped to their key backup data
     * @return updated backup etag and key count
     * @throws NullPointerException if {@code version} or {@code rooms} is {@code null}
     * @throws MatrixException      if the backup is unknown, not current, or the homeserver rejects the authenticated
     *                                  request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3room_keyskeys PUT
     *       /_matrix/client/v3/room_keys/keys
     */
    RoomKeysUpdateResponse storeRoomKeys(String version, Map<RoomId, RoomKeyBackup> rooms);

    /**
     * Stores backed-up keys for one room.
     *
     * @param version  backup version identifier
     * @param roomId   room whose keys are stored
     * @param roomKeys key backup data for the room
     * @return updated backup etag and key count
     * @throws NullPointerException if any parameter is {@code null}
     * @throws MatrixException      if the backup is unknown, not current, or the homeserver rejects the authenticated
     *                                  request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3room_keyskeysroomid PUT
     *       /_matrix/client/v3/room_keys/keys/{roomId}
     */
    RoomKeysUpdateResponse storeRoomKeys(String version, RoomId roomId, RoomKeyBackup roomKeys);

    /**
     * Stores one key in a room's backup.
     *
     * @param version   backup version identifier
     * @param roomId    room containing the key
     * @param sessionId Megolm session identifier
     * @param roomKey   key backup data
     * @return updated backup etag and key count
     * @throws NullPointerException if any parameter is {@code null}
     * @throws MatrixException      if the backup is unknown, not current, or the homeserver rejects the authenticated
     *                                  request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3room_keyskeysroomidsessionid PUT
     *       /_matrix/client/v3/room_keys/keys/{roomId}/{sessionId}
     */
    RoomKeysUpdateResponse storeRoomKey(String version, RoomId roomId, String sessionId, KeyBackupData roomKey);

    /**
     * Deletes all backed-up keys in a backup version.
     *
     * @param version backup version identifier
     * @param etag    optional etag to include with the delete request, or {@code null} to omit it
     * @return updated backup etag and key count
     * @throws NullPointerException if {@code version} is {@code null}
     * @throws MatrixException      if the backup is unknown or the homeserver rejects the authenticated request,
     *                                  including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3room_keyskeys DELETE
     *       /_matrix/client/v3/room_keys/keys
     */
    RoomKeysUpdateResponse deleteRoomKeys(String version, String etag);

    /**
     * Deletes all backed-up keys for one room.
     *
     * @param version backup version identifier
     * @param roomId  room whose keys are deleted
     * @param etag    optional etag to include with the delete request, or {@code null} to omit it
     * @return updated backup etag and key count
     * @throws NullPointerException if {@code version} or {@code roomId} is {@code null}
     * @throws MatrixException      if the backup is unknown or the homeserver rejects the authenticated request,
     *                                  including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3room_keyskeysroomid DELETE
     *       /_matrix/client/v3/room_keys/keys/{roomId}
     */
    RoomKeysUpdateResponse deleteRoomKeys(String version, RoomId roomId, String etag);

    /**
     * Deletes one key from a room's backup.
     *
     * @param version   backup version identifier
     * @param roomId    room containing the key
     * @param sessionId Megolm session identifier
     * @param etag      optional etag to include with the delete request, or {@code null} to omit it
     * @return updated backup etag and key count
     * @throws NullPointerException if {@code version}, {@code roomId}, or {@code sessionId} is {@code null}
     * @throws MatrixException      if the backup is unknown or the homeserver rejects the authenticated request,
     *                                  including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3room_keyskeysroomidsessionid DELETE
     *       /_matrix/client/v3/room_keys/keys/{roomId}/{sessionId}
     */
    RoomKeysUpdateResponse deleteRoomKey(String version, RoomId roomId, String sessionId, String etag);
}
