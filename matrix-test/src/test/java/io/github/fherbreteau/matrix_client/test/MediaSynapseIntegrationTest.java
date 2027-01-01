package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.MediaManagement;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.model.media.CreateContentResponse;
import io.github.fherbreteau.matrix_client.test.homeserver.BaselineMatrix;
import io.github.fherbreteau.matrix_client.test.homeserver.Feature;
import io.github.fherbreteau.matrix_client.test.homeserver.Homeserver;
import io.github.fherbreteau.matrix_client.test.homeserver.RequiresFeatures;

/** The media repository. */
@BaselineMatrix
@RequiresFeatures({ Feature.REGISTRATION, Feature.MEDIA_REPOSITORY })
class MediaSynapseIntegrationTest {

    @Test
    @Disabled("SDK defects: getConfig() reads m.upload_size instead of m.upload.size, and does not log the client in")
    void readsTheUploadLimit(Homeserver server) {
        assertThat(media(server).getConfig()).isPositive();
    }

    @Test
    void uploadsAndDownloadsContent(Homeserver server) {
        MediaManagement media = media(server);
        String text = Homeserver.unique("content");

        URI mxc = media.upload(text, "text/plain", "original.txt");
        Response download = media.download(mxc.getAuthority(), id(mxc), null);
        Response renamed = media.download(mxc.getAuthority(), id(mxc), "renamed.txt", null);

        assertThat(download.binaryBody()).asString(StandardCharsets.UTF_8).isEqualTo(text);
        assertThat(renamed.binaryBody()).asString(StandardCharsets.UTF_8).isEqualTo(text);
        assertThat(renamed.getHeader("Content-Disposition")).contains("renamed.txt");
    }

    @Test
    void uploadsToAReservedUri(Homeserver server) {
        MediaManagement media = media(server);
        byte[] content = Homeserver.unique("reserved").getBytes(StandardCharsets.UTF_8);

        CreateContentResponse reserved = media.createContent();
        URI mxc = reserved.contentUri();
        media.upload(mxc.getAuthority(), id(mxc), content, "application/octet-stream", null);

        assertThat(media.download(mxc.getAuthority(), id(mxc), null).binaryBody()).isEqualTo(content);
    }

    @Test
    void scalesAnImage(Homeserver server) throws IOException {
        MediaManagement media = media(server);
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(128, 128, BufferedImage.TYPE_INT_RGB), "png", png);
        URI mxc = media.upload(png.toByteArray(), "image/png", "square.png");

        Response thumbnail = media.thumbnail(mxc.getAuthority(), id(mxc), 32, 32, "crop", null, null);

        BufferedImage scaled = ImageIO.read(new ByteArrayInputStream(thumbnail.binaryBody()));
        assertThat(scaled.getWidth()).isEqualTo(32);
        assertThat(scaled.getHeight()).isEqualTo(32);
    }

    private static MediaManagement media(Homeserver server) {
        return server.register().client().mediaManagement();
    }

    private static String id(URI mxc) {
        return mxc.getPath().substring(1);
    }
}
