package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.Map;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.EncryptionManagement;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.CreateKeyBackupVersionRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.KeyBackupAlgorithm;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.KeyBackupData;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.KeyBackupVersionResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.RoomKeyBackup;
import io.github.fherbreteau.matrix_client.model.e2ee.backup.UpdateKeyBackupVersionRequest;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;

/** Server-side backup of room keys. The key material is opaque to the server. */
@BaselineMatrix
class KeyBackupSynapseIntegrationTest {

    private static final KeyBackupAlgorithm ALGORITHM = KeyBackupAlgorithm.M_MEGOLM_BACKUP_V1_CURVE25519_AES_SHA2;

    @Test
    void managesBackupVersions(Homeserver server) {
        EncryptionManagement encryption = server.register().client().encryptionManagement();
        String first = EncryptionTestKeys.random();

        String version = create(encryption, first);

        assertThat(encryption.getKeyBackupVersion().version()).isEqualTo(version);
        assertThat(encryption.getKeyBackupVersion(version).authData()).containsEntry("public_key", first);

        encryption.deleteKeyBackupVersion(version);
        assertThatExceptionOfType(MatrixException.class).isThrownBy(() -> encryption.getKeyBackupVersion(version))
                .returns("M_NOT_FOUND", MatrixException::getCode);
    }

    @Test
    void storesReadsAndDeletesRoomKeys(Homeserver server) {
        EncryptionManagement encryption = server.register().client().encryptionManagement();
        String version = create(encryption, EncryptionTestKeys.random());
        RoomId room = room(server);
        KeyBackupData key = key();

        assertThat(encryption.storeRoomKeys(version, room, new RoomKeyBackup(Map.of("one", key, "two", key))).count())
                .isEqualTo(2);
        assertThat(encryption.storeRoomKey(version, room, "three", key).count()).isEqualTo(3);

        assertThat(encryption.getRoomKeys(version).get(room).sessions()).containsOnlyKeys("one", "two", "three");
        assertThat(encryption.getRoomKeys(version, room)).containsOnlyKeys("one", "two", "three");
        assertThat(encryption.getRoomKey(version, room, "one")).isEqualTo(key);

        KeyBackupVersionResponse stored = encryption.getKeyBackupVersion(version);
        assertThat(stored.count()).isEqualTo(3);
        assertThat(encryption.deleteRoomKey(version, room, "one", stored.etag()).count()).isEqualTo(2);
        assertThat(encryption.deleteRoomKeys(version, room, encryption.getKeyBackupVersion(version).etag()).count())
                .isZero();
        encryption.storeRoomKey(version, room, "four", key);
        assertThat(encryption.deleteRoomKeys(version, encryption.getKeyBackupVersion(version).etag()).count()).isZero();
    }

    @Test
    @Disabled("SDK defect: the body of the update is an empty object, which the SDK decodes as a backup version")
    void updatesTheAuthenticationDataOfAVersion(Homeserver server) {
        EncryptionManagement encryption = server.register().client().encryptionManagement();
        String version = create(encryption, EncryptionTestKeys.random());
        String second = EncryptionTestKeys.random();

        encryption.updateKeyBackupVersion(version,
                new UpdateKeyBackupVersionRequest(ALGORITHM, Map.of("public_key", second), version));

        assertThat(encryption.getKeyBackupVersion(version).authData()).containsEntry("public_key", second);
    }

    @Test
    @Disabled("SDK defect: the keys of all rooms are sent without their \"rooms\" property")
    void storesTheKeysOfSeveralRooms(Homeserver server) {
        EncryptionManagement encryption = server.register().client().encryptionManagement();
        String version = create(encryption, EncryptionTestKeys.random());
        RoomId room = room(server);
        KeyBackupData key = key();

        assertThat(encryption.storeRoomKeys(version, Map.of(room, new RoomKeyBackup(Map.of("one", key)))).count())
                .isEqualTo(1);
    }

    private static RoomId room(Homeserver server) {
        return RoomId.of("!" + Homeserver.unique("room") + ":" + server.serverName());
    }

    private static KeyBackupData key() {
        return new KeyBackupData(1, 0, true, Map.of("ciphertext", EncryptionTestKeys.random()));
    }

    private static String create(EncryptionManagement encryption, String publicKey) {
        return encryption
                .createKeyBackupVersion(new CreateKeyBackupVersionRequest(ALGORITHM, Map.of("public_key", publicKey)));
    }
}
