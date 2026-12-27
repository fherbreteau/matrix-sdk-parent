package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.e2ee.SignatureUploadFailure;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.e2ee.Dummy;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.KeyBackupVersionCreatedResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.KeysUploadResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.RoomKeyKeysResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.SignaturesUploadResponse;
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
import io.github.fherbreteau.matrix_client.model.e2ee.backup.KeyBackupAlgorithm;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.KeyBackupData;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.KeyBackupVersionResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.RoomKeyBackup;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.RoomKeysUpdateResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.UpdateKeyBackupVersionRequest;
import io.github.fherbreteau.matrix_client.core.transport.Response;

class EncryptionManagementImplTest extends ManagementTestSupport {
    private EncryptionManagementImpl management() {
        return new EncryptionManagementImpl(BASE_URI, transport, codec, authentication);
    }

    @Test
    void coversKeysAndBackupVersionEndpoints() {
        Map<String, Object> raw = Map.of("one_time_key_counts", 3);
        codec.values.put(Map.class, raw);
        codec.values.put(KeysUploadResponse.class, new KeysUploadResponse(Map.of(KeyAlgorithm.ED25519, 2)));
        KeysQueryResponse queried = new KeysQueryResponse(null, null, null, null, null);
        KeysClaimResponse claimed = new KeysClaimResponse(null, Map.of());
        KeysChangesResponse changed = new KeysChangesResponse(List.of(), List.of());
        KeyBackupAlgorithm backupAlgorithm = KeyBackupAlgorithm.M_MEGOLM_BACKUP_V1_CURVE25519_AES_SHA2;
        KeyBackupVersionResponse version = new KeyBackupVersionResponse(backupAlgorithm, Map.of(), 1, "etag", "v1");
        RoomKeysUpdateResponse updated = new RoomKeysUpdateResponse("etag2", 2);
        codec.values.put(KeysQueryResponse.class, queried);
        codec.values.put(KeysClaimResponse.class, claimed);
        codec.values.put(KeysChangesResponse.class, changed);
        codec.values.put(KeyBackupVersionResponse.class, version);
        codec.values.put(KeyBackupVersionCreatedResponse.class, new KeyBackupVersionCreatedResponse("v2"));
        codec.values.put(RoomKeysUpdateResponse.class, updated);
        codec.values.put(SignaturesUploadResponse.class, new SignaturesUploadResponse(Map.of()));
        RoomKeyKeysResponse roomKeyKeysResponse = new RoomKeyKeysResponse(Map.of());
        RoomKeyBackup roomKeyBackup = new RoomKeyBackup(Map.of());
        KeyBackupData keyBackupData = new KeyBackupData(1, 0, true, Map.of());
        codec.values.put(RoomKeyKeysResponse.class, roomKeyKeysResponse);
        codec.values.put(RoomKeyBackup.class, roomKeyBackup);
        codec.values.put(KeyBackupData.class, keyBackupData);
        EncryptionManagementImpl management = management();

        assertThat(management.uploadKeys(new KeysUploadRequest(null, Map.of(), Map.of())))
                .containsEntry(KeyAlgorithm.ED25519, 2);
        assertThat(management.queryKeys(new KeysQueryRequest(Map.of(), Duration.ofMillis(40)))).isEqualTo(queried);
        assertThat(transport.request.body()).isEqualTo("{}");
        assertThat(management.claimKeys(new KeysClaimRequest(Map.of(), null))).isEqualTo(claimed);
        assertThat(management.getKeyChanges("a b", null)).isEqualTo(changed);
        assertThat(transport.request.url().getRawQuery()).isEqualTo("from=a%20b");
        management.getKeyChanges("from", "to");
        assertThat(transport.request.url().getRawQuery()).isEqualTo("from=from&to=to");
        management.uploadCrossSigningKeys(new CrossSigningKeysUploadRequest(null, null, null, null));
        assertThat(management.uploadSignatures(Map.of())).isEmpty();
        management.sendToDevice("m.test", "txn", Map.of(new UserId("@alice:example.org"), Map.of()));
        assertThat(transport.request.url().getRawPath()).endsWith("/sendToDevice/m.test/txn");
        assertThat(management.getKeyBackupVersion()).isEqualTo(version);
        assertThat(management.getKeyBackupVersion("v1")).isEqualTo(version);
        assertThat(management.createKeyBackupVersion(new CreateKeyBackupVersionRequest(backupAlgorithm, Map.of())))
                .isEqualTo("v2");
        assertThat(management.updateKeyBackupVersion("v1",
                new UpdateKeyBackupVersionRequest(backupAlgorithm, Map.of(), null))).isEqualTo(version);
        management.deleteKeyBackupVersion("v1");
        assertThat(management.getRoomKeys("v1")).isEqualTo(roomKeyKeysResponse.rooms());
        assertThat(management.getRoomKeys("v1", new RoomId("!room:example.org"))).isEqualTo(roomKeyBackup.sessions());
        assertThat(management.getRoomKey("v1", new RoomId("!room:example.org"), "session")).isEqualTo(keyBackupData);
        assertThat(management.storeRoomKeys("v1", Map.of())).isEqualTo(updated);
        assertThat(management.storeRoomKeys("v1", new RoomId("!room:example.org"), new RoomKeyBackup(Map.of())))
                .isEqualTo(updated);
        assertThat(management.storeRoomKey("v1", new RoomId("!room:example.org"), "session", keyBackupData))
                .isEqualTo(updated);
        assertThat(management.deleteRoomKeys("v1", null)).isEqualTo(updated);
        assertThat(management.deleteRoomKeys("v1", new RoomId("!room:example.org"), null)).isEqualTo(updated);
        assertThat(management.deleteRoomKey("v1", new RoomId("!room:example.org"), "session", null)).isEqualTo(updated);
    }

    @Test
    void mapsEndpointErrorsAndConditionalQueryParameters() {
        EncryptionManagementImpl management = management();
        failWithForbidden();
        assertThatThrownBy(() -> management.deleteRoomKeys("v1", null)).isInstanceOf(ForbiddenMatrixException.class);
        transport.response = new Response(200, Map.of(), "ok");
        codec.values.put(RoomKeysUpdateResponse.class, new RoomKeysUpdateResponse("etag", 1));
        management.deleteRoomKeys("v1", "e tag");
        assertThat(transport.request.url().getRawQuery()).isEqualTo("version=v1&etag=e%20tag");
        management.deleteRoomKeys("v1", new RoomId("!room:example.org"), null);
        assertThat(transport.request.url().getRawQuery()).isEqualTo("version=v1");
        management.deleteRoomKey("v1", new RoomId("!room:example.org"), "s", "tag");
        assertThat(transport.request.url().getRawQuery()).contains("etag=tag");
    }

    @Test
    void sendsToDeviceContentsOfTheRequestedType() {
        transport.response = new Response(200, Map.of(), "ok");
        UserId user = new UserId("@alice:example.org");

        management().sendToDevice("m.dummy", "txn", Map.of(user, Map.of(new DeviceId("*"), new Dummy(Map.of()))));

        assertThat(transport.request.url().getRawPath()).endsWith("/sendToDevice/m.dummy/txn");
    }

    @Test
    void rejectsToDeviceContentOfAnotherTypeWithoutSendingIt() {
        UserId user = new UserId("@alice:example.org");
        Map<UserId, Map<DeviceId, EventContent>> messages = Map.of(user,
                Map.of(new DeviceId("DEVICE"), new Dummy(Map.of())));
        EncryptionManagementImpl management = management();

        assertThatIllegalArgumentException().isThrownBy(() -> management.sendToDevice("m.other", "txn", messages));
        assertThat(transport.request).isNull();
    }

    @Test
    void returnsSignatureUploadFailures() {
        transport.response = new Response(200, Map.of(), "ok");
        UserId user = new UserId("@alice:example.org");
        Map<UserId, Map<String, SignatureUploadFailure>> failures = Map.of(user,
                Map.of("DEVICE", new SignatureUploadFailure("M_INVALID_SIGNATURE", null)));
        codec.values.put(SignaturesUploadResponse.class, new SignaturesUploadResponse(failures));

        assertThat(management().uploadSignatures(Map.of())).isEqualTo(failures);

        codec.values.put(SignaturesUploadResponse.class, new SignaturesUploadResponse(null));
        assertThat(management().uploadSignatures(Map.of())).isEmpty();
    }
}
