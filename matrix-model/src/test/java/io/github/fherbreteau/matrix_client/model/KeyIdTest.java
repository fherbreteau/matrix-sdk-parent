package io.github.fherbreteau.matrix_client.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.model.e2ee.KeyAlgorithm;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyId;

class KeyIdTest {

    @Test
    void roundTripsEveryAlgorithmThroughItsWireValue() {
        for (KeyAlgorithm algorithm : KeyAlgorithm.values()) {
            KeyId keyId = new KeyId(algorithm, "AAAA");

            assertThat(keyId).hasToString(algorithm.wireValue() + ":AAAA");
            assertThat(KeyId.of(keyId.toString())).isEqualTo(keyId);
        }
    }

    @Test
    void buildsTheIdentifierOfADeviceKey() {
        assertThat(KeyId.of(KeyAlgorithm.ED25519, new DeviceId("DEVICE"))).hasToString("ed25519:DEVICE");
    }

    @Test
    void rejectsValuesWithoutAKnownAlgorithm() {
        for (String value : List.of("ed25519", "ED25519:DEVICE", "unknown:DEVICE")) {
            assertThatIllegalArgumentException().isThrownBy(() -> KeyId.of(value));
        }
    }
}
