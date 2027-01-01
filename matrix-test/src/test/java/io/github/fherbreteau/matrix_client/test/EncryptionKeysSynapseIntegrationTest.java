package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.EncryptionManagement;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.e2ee.Key;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyAlgorithm;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyId;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysClaimRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysClaimResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysQueryRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysQueryResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysUploadRequest;
import io.github.fherbreteau.matrix_client.model.events.ToDeviceEvent;
import io.github.fherbreteau.matrix_client.model.events.e2ee.Dummy;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.TestUser;

/** Device keys, one-time keys and to-device messages between the devices of two users. */
@BaselineMatrix
class EncryptionKeysSynapseIntegrationTest {

    @Test
    void publishesKeysWhichAnotherDeviceReadsAndClaims(Homeserver server) {
        TestUser alice = server.register();
        TestUser bob = server.register();
        RoomManagement room = Homeserver.createPublicRoom(alice);
        bob.client().getRoomById(room.roomId()).join();
        MatrixClient aliceClient = alice.client();
        String before = sync(aliceClient, null).nextBatch();
        DeviceId device = bob.client().userDataManagement().whoAmI().deviceId();
        EncryptionTestKeys keys = new EncryptionTestKeys();
        KeyId oneTimeKey = new KeyId(KeyAlgorithm.CURVE25519, "AAAAAQ");
        String value = EncryptionTestKeys.random();

        Map<KeyAlgorithm, Integer> counts = bob.client().encryptionManagement().uploadKeys(
                new KeysUploadRequest(keys.deviceKeys(bob.userId(), device), Map.of(oneTimeKey, new Key(value)), null));

        assertThat(counts).containsEntry(KeyAlgorithm.CURVE25519, 1);

        EncryptionManagement encryption = aliceClient.encryptionManagement();
        KeysQueryResponse query = encryption
                .queryKeys(new KeysQueryRequest(Map.of(bob.userId(), List.of()), Duration.ofSeconds(10)));
        assertThat(query.deviceKeys().get(bob.userId()).get(device).keys())
                .containsEntry(KeyId.of(KeyAlgorithm.ED25519, device), keys.publicKey());

        KeysClaimResponse claim = encryption.claimKeys(new KeysClaimRequest(
                Map.of(bob.userId(), Map.of(device, KeyAlgorithm.CURVE25519)), Duration.ofSeconds(10)));
        assertThat(claim.oneTimeKeys().get(bob.userId()).get(device)).containsOnlyKeys(oneTimeKey);
        assertThat(claim.oneTimeKeys().get(bob.userId()).get(device).get(oneTimeKey).value()).isEqualTo(value);

        String after = Homeserver.await(() -> sync(aliceClient, before), response -> response.deviceLists() != null
                && response.deviceLists().changed() != null && response.deviceLists().changed().contains(bob.userId()))
                .nextBatch();
        assertThat(encryption.getKeyChanges(before, after).changed()).contains(bob.userId());
    }

    @Test
    void sendsAMessageToADevice(Homeserver server) {
        TestUser alice = server.register();
        TestUser bob = server.register();
        DeviceId device = bob.client().userDataManagement().whoAmI().deviceId();

        alice.client().encryptionManagement().sendToDevice(Dummy.TYPE, UUID.randomUUID().toString(),
                Map.of(bob.userId(), Map.of(device, new Dummy(Map.of()))));

        SyncResponse received = Homeserver.await(() -> sync(bob.client(), null),
                response -> response.toDevice() != null && !response.toDevice().events().isEmpty());
        assertThat(received.toDevice().events()).extracting(ToDeviceEvent::type, ToDeviceEvent::sender)
                .containsExactly(tuple(Dummy.TYPE, alice.userId()));
    }

    private static SyncResponse sync(MatrixClient client, String since) {
        return client.syncClient().syncImmediate(null, null, null, since, null);
    }
}
