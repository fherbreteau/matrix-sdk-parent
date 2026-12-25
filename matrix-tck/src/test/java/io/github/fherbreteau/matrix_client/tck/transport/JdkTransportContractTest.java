package io.github.fherbreteau.matrix_client.tck.transport;

import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport;

class JdkTransportContractTest extends TransportContractTest {

    @Override
    Transport createTransport() {
        return new JdkHttpTransport();
    }
}
