package io.github.fherbreteau.matrix_client.test;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.Signature;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.codec.CanonicalJsonWriter;
import io.github.fherbreteau.matrix_client.jackson2.Jackson2JsonCodec;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.e2ee.DeviceKeys;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyAlgorithm;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyId;

/**
 * Ed25519 keys and signatures made with the JDK only. The other keys are random text: the server does not read them.
 */
final class EncryptionTestKeys {

    private static final Base64.Encoder BASE64 = Base64.getEncoder().withoutPadding();

    private final KeyPair pair;

    EncryptionTestKeys() {
        try {
            pair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Ed25519 is not available", e);
        }
    }

    /** The unpadded base64 form of the raw public key, which ends its X.509 encoding. */
    String publicKey() {
        byte[] encoded = pair.getPublic().getEncoded();
        return BASE64.encodeToString(Arrays.copyOfRange(encoded, encoded.length - 32, encoded.length));
    }

    /** Signs the canonical JSON of an object without its signatures. */
    String sign(Object signed) {
        Jackson2JsonCodec codec = new Jackson2JsonCodec();
        @SuppressWarnings("unchecked")
        Map<String, Object> json = new LinkedHashMap<>(codec.deserialize(codec.serialize(signed), Map.class));
        json.remove("signatures");
        json.remove("unsigned");
        try {
            Signature signature = Signature.getInstance("Ed25519");
            signature.initSign(pair.getPrivate());
            signature.update(CanonicalJsonWriter.write(json).getBytes(StandardCharsets.UTF_8));
            return BASE64.encodeToString(signature.sign());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to sign", e);
        }
    }

    /** The identity keys of a device, signed by its own Ed25519 key. */
    DeviceKeys deviceKeys(UserId userId, DeviceId deviceId) {
        Map<KeyId, String> keys = Map.of(KeyId.of(KeyAlgorithm.ED25519, deviceId), publicKey(),
                KeyId.of(KeyAlgorithm.CURVE25519, deviceId), random());
        List<String> algorithms = List.of("m.olm.v1.curve25519-aes-sha2", "m.megolm.v1.aes-sha2");
        DeviceKeys unsigned = new DeviceKeys(userId, deviceId, algorithms, keys, Map.of());
        return new DeviceKeys(userId, deviceId, algorithms, keys,
                Map.of(userId, Map.of(KeyId.of(KeyAlgorithm.ED25519, deviceId), sign(unsigned))));
    }

    static String random() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return BASE64.encodeToString(bytes);
    }
}
