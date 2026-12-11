package io.github.fherbreteau.matrix_client.tck.codec;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.jsonb.JsonbJsonCodec;

class JsonbJsonCodecContractTest extends JsonCodecContractTest {

    private final JsonCodec codec = new JsonbJsonCodec();

    @Override
    protected JsonCodec codec() {
        return codec;
    }
}
