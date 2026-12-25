package io.github.fherbreteau.matrix_client.tck.transport;

import org.apache.hc.client5.http.impl.classic.HttpClients;

import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.http.apache5.Apache5HttpTransport;

class Apache5ClassicOnlyStreamingTransportContractTest extends StreamingTransportContractTest {

    @Override
    Transport createTransport() {
        return new Apache5HttpTransport(HttpClients.custom().disableRedirectHandling().build());
    }
}
