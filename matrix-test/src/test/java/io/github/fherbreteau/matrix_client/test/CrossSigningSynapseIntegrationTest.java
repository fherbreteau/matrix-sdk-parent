package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.EncryptionManagement;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.e2ee.CrossSigningKey;
import io.github.fherbreteau.matrix_client.model.e2ee.CrossSigningKeyUsage;
import io.github.fherbreteau.matrix_client.model.e2ee.CrossSigningKeysUploadRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.DeviceKeys;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyAlgorithm;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyId;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysQueryRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysQueryResponse;
import io.github.fherbreteau.matrix_client.model.e2ee.KeysUploadRequest;
import io.github.fherbreteau.matrix_client.model.e2ee.Signed;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.TestUser;

/** Cross-signing keys and signatures, which the server verifies. */
@BaselineMatrix
class CrossSigningSynapseIntegrationTest {

    @Test
    void publishesCrossSigningKeysAndSignaturesWhichTheServerAccepts(Homeserver server) {
        TestUser user = server.register();
        UserId userId = user.userId();
        EncryptionManagement encryption = user.client().encryptionManagement();
        DeviceId device = user.client().userDataManagement().whoAmI().deviceId();
        EncryptionTestKeys deviceKey = new EncryptionTestKeys();
        DeviceKeys deviceKeys = deviceKey.deviceKeys(userId, device);
        encryption.uploadKeys(new KeysUploadRequest(deviceKeys, null, null));
        EncryptionTestKeys master = new EncryptionTestKeys();
        EncryptionTestKeys selfSigning = new EncryptionTestKeys();
        EncryptionTestKeys userSigning = new EncryptionTestKeys();

        CrossSigningKey masterKey = key(userId, CrossSigningKeyUsage.MASTER, master, null);
        CrossSigningKey selfSigningKey = key(userId, CrossSigningKeyUsage.SELF_SIGNING, selfSigning, master);
        CrossSigningKey userSigningKey = key(userId, CrossSigningKeyUsage.USER_SIGNING, userSigning, master);
        // No authentication is asked for the first cross-signing keys of an account.
        encryption.uploadCrossSigningKeys(
                new CrossSigningKeysUploadRequest(masterKey, selfSigningKey, userSigningKey, null));

        // The device is signed by the self-signing key, and the master key by the device.
        KeyId selfSigningId = new KeyId(KeyAlgorithm.ED25519, selfSigning.publicKey());
        DeviceKeys signedDevice = new DeviceKeys(userId, device, deviceKeys.algorithms(), deviceKeys.keys(),
                Map.of(userId, Map.of(selfSigningId, selfSigning.sign(deviceKeys))));
        KeyId deviceKeyId = KeyId.of(KeyAlgorithm.ED25519, device);
        CrossSigningKey signedMaster = new CrossSigningKey(userId, masterKey.usage(), masterKey.keys(),
                Map.of(userId, Map.of(deviceKeyId, deviceKey.sign(masterKey))));
        Map<String, Signed> signatures = new LinkedHashMap<>();
        signatures.put(device.value(), signedDevice);
        signatures.put(master.publicKey(), signedMaster);

        assertThat(encryption.uploadSignatures(Map.of(userId, signatures))).isEmpty();

        KeysQueryResponse query = encryption
                .queryKeys(new KeysQueryRequest(Map.of(userId, List.of()), Duration.ofSeconds(10)));
        assertThat(query.masterKeys().get(userId).keys()).isEqualTo(masterKey.keys());
        assertThat(query.masterKeys().get(userId).signatures().get(userId)).containsKey(deviceKeyId);
        assertThat(query.selfSigningKeys().get(userId).keys()).isEqualTo(selfSigningKey.keys());
        assertThat(query.userSigningKeys().get(userId).keys()).isEqualTo(userSigningKey.keys());
        assertThat(query.deviceKeys().get(userId).get(device).signatures().get(userId)).containsKeys(deviceKeyId,
                selfSigningId);
    }

    private static CrossSigningKey key(UserId userId, CrossSigningKeyUsage usage, EncryptionTestKeys key,
            EncryptionTestKeys signer) {
        Map<KeyId, String> keys = Map.of(new KeyId(KeyAlgorithm.ED25519, key.publicKey()), key.publicKey());
        CrossSigningKey unsigned = new CrossSigningKey(userId, List.of(usage), keys, null);
        if (signer == null) {
            return unsigned;
        }
        return new CrossSigningKey(userId, List.of(usage), keys,
                Map.of(userId, Map.of(new KeyId(KeyAlgorithm.ED25519, signer.publicKey()), signer.sign(unsigned))));
    }
}
