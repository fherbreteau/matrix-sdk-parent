package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MatrixClientFactory;
import io.github.fherbreteau.matrix_client.core.MediaDownload;
import io.github.fherbreteau.matrix_client.core.MediaManagement;
import io.github.fherbreteau.matrix_client.core.exception.ResponseMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.http.apache5.Apache5HttpTransport;
import io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport;
import io.github.fherbreteau.matrix_client.http.okhttp.OkHttpTransport;
import io.github.fherbreteau.matrix_client.jackson2.Jackson2JsonCodec;
import io.github.fherbreteau.matrix_client.model.media.CreateContentResponse;
import io.github.fherbreteau.matrix_client.test.EnableMatrix.RateLimit;
import io.github.fherbreteau.matrix_client.test.EnableMatrix.RateLimitName;

/**
 * Media streamed through each HTTP transport against Synapse.
 */
@EnableMatrix(image = "matrixdotorg/synapse:v1.164.1", rateLimits = {
        @RateLimit(name = RateLimitName.LOGIN_ADDRESS, perSecond = 100, burstCount = 100),
        @RateLimit(name = RateLimitName.LOGIN_ACCOUNT, perSecond = 100, burstCount = 100),
        @RateLimit(name = RateLimitName.MEDIA_CREATE, perSecond = 100, burstCount = 100) })
class MediaStreamingSynapseIntegrationTest {

    // Below the default max_upload_size of Synapse, well above the buffers of the clients.
    private static final int SIZE = 30 * 1024 * 1024;
    private static final String TYPE = "application/octet-stream";

    private static final List<Supplier<Transport>> TRANSPORTS = List.of(JdkHttpTransport::new, OkHttpTransport::new,
            Apache5HttpTransport::new);

    @Test
    void roundTripsALargeFileWithEveryTransport(MatrixServer server) throws Exception {
        for (Supplier<Transport> transport : TRANSPORTS) {
            try (MatrixClient client = client(server, transport.get())) {
                MediaManagement media = client.mediaManagement();
                DigestInputStream sent = digest(new Generated(SIZE));

                URI mxc = media.upload(sent, SIZE, TYPE, "large.bin");

                assertThat(download(media, mxc)).isEqualTo(sent.getMessageDigest().digest());
            }
        }
    }

    @Test
    void uploadsToAReservedUriAndReportsMediaNotUploadedYet(MatrixServer server) throws Exception {
        try (MatrixClient client = client(server, new JdkHttpTransport())) {
            MediaManagement media = client.mediaManagement();
            CreateContentResponse reserved = media.createContent();
            String serverName = reserved.contentUri().getAuthority();
            String mediaId = reserved.contentUri().getPath().substring(1);

            Duration timeout = Duration.ofMillis(100);

            assertThatExceptionOfType(ResponseMatrixException.class)
                    .isThrownBy(() -> media.downloadStream(serverName, mediaId, null, timeout))
                    .satisfies(failure -> assertThat(failure.getCode()).isEqualTo("M_NOT_YET_UPLOADED"));

            DigestInputStream sent = digest(new Generated(1024));
            media.upload(serverName, mediaId, sent, 1024, TYPE, null);

            assertThat(download(media, reserved.contentUri())).isEqualTo(sent.getMessageDigest().digest());
        }
    }

    private static MatrixClient client(MatrixServer server, Transport transport) {
        return MatrixClientFactory.factory(server.baseUri()).jsonCodec(new Jackson2JsonCodec()).transport(transport)
                .withUsernamePassword(server.username(), server.password()).build();
    }

    private static byte[] download(MediaManagement media, URI mxc) throws IOException, NoSuchAlgorithmException {
        try (MediaDownload download = media.downloadStream(mxc.getAuthority(), mxc.getPath().substring(1), null, null);
                DigestInputStream received = digest(download.content())) {
            received.transferTo(OutputStream.nullOutputStream());
            return received.getMessageDigest().digest();
        }
    }

    private static DigestInputStream digest(InputStream content) throws NoSuchAlgorithmException {
        return new DigestInputStream(content, MessageDigest.getInstance("SHA-256"));
    }

    /** Bytes produced on demand, so that the content to upload is never held in memory. */
    private static final class Generated extends InputStream {
        private final int size;
        private int position;

        private Generated(int size) {
            this.size = size;
        }

        @Override
        public int read() {
            return position < size ? position++ % 251 : -1;
        }
    }
}
