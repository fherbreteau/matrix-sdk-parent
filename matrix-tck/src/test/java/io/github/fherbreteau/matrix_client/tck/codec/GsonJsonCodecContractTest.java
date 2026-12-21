package io.github.fherbreteau.matrix_client.tck.codec;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.gson.GsonJsonCodec;

class GsonJsonCodecContractTest extends SyncPerformanceContractTest {
    private final JsonCodec codec = new GsonJsonCodec();

    @Override
    protected JsonCodec codec() {
        return codec;
    }
}
