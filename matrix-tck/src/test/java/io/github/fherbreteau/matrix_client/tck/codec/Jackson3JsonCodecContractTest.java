package io.github.fherbreteau.matrix_client.tck.codec;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.jackson3.Jackson3JsonCodec;

class Jackson3JsonCodecContractTest extends SyncPerformanceContractTest {
    private final JsonCodec codec = new Jackson3JsonCodec();

    @Override
    protected JsonCodec codec() {
        return codec;
    }
}
