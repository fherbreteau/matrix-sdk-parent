package io.github.fherbreteau.matrix_client.tck.transport;

import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.http.okhttp.OkHttpTransport;

class OkHttpStreamingTransportContractTest extends StreamingTransportContractTest {

    @Override
    Transport createTransport() {
        return new OkHttpTransport();
    }
}
