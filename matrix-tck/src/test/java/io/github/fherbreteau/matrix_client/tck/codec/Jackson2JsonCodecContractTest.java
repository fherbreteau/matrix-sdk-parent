package io.github.fherbreteau.matrix_client.tck.codec;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.jackson2.Jackson2JsonCodec;

class Jackson2JsonCodecContractTest extends SyncPerformanceContractTest {
    private final JsonCodec codec = new Jackson2JsonCodec();

    @Override
    protected JsonCodec codec() {
        return codec;
    }
}
