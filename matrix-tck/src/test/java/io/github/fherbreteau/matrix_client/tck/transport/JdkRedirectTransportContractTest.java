package io.github.fherbreteau.matrix_client.tck.transport;

import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport;

class JdkRedirectTransportContractTest extends RedirectTransportContractTest {

    @Override
    Transport createTransport() {
        return new JdkHttpTransport();
    }
}
