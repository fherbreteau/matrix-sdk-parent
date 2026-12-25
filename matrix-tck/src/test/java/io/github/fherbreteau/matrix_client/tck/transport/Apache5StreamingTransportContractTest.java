package io.github.fherbreteau.matrix_client.tck.transport;

import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.http.apache5.Apache5HttpTransport;

class Apache5StreamingTransportContractTest extends StreamingTransportContractTest {

    @Override
    Transport createTransport() {
        return new Apache5HttpTransport();
    }
}
