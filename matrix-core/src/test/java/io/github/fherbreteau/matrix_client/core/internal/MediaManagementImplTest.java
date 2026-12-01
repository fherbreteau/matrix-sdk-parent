package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ContentUriResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.MediaConfigResponse;
import io.github.fherbreteau.matrix_client.model.media.CreateContentResponse;
import io.github.fherbreteau.matrix_client.model.media.UrlPreviewResponse;

class MediaManagementImplTest extends ManagementTestSupport {
    private MediaManagementImpl management() {
        return new MediaManagementImpl(BASE_URI, transport, codec, authentication);
    }

    @Test
    void coversMediaMetadataDownloadAndUploads() {
        codec.values.put(MediaConfigResponse.class, new MediaConfigResponse(1048576L));
        codec.values.put(UrlPreviewResponse.class, new UrlPreviewResponse(null, null, Map.of("og:title", "Title")));
        codec.values.put(CreateContentResponse.class, new CreateContentResponse(URI.create("mxc://example/id"), null));
        codec.values.put(ContentUriResponse.class, new ContentUriResponse(URI.create("mxc://example/id")));

        MediaManagementImpl management = management();
        assertThat(management.getConfig()).isEqualTo(1048576L);
        assertThat(management.previewUrl("https://example.org/a b", 12L).otherProperties()).containsEntry("og:title",
                "Title");
        assertThat(transport.request.url().getRawQuery()).contains("url=https%3A%2F%2Fexample.org%2Fa%20b", "ts=12");
        assertThat(management.createContent().contentUri()).isEqualTo(URI.create("mxc://example/id"));
        assertThat(management.download("example.org", "id", true).isSuccess()).isTrue();
        assertThat(transport.request.url().getRawQuery()).contains("allow_remote=true");
        management.download("example.org", "id", "file.txt", null);
        assertThat(transport.request.url().getRawPath()).endsWith("/file.txt");
        management.thumbnail("example.org", "id", 32, 64, "crop", false, true);
        assertThat(transport.request.url().getRawQuery()).contains("width=32", "height=64", "method=crop",
                "allow_remote=false", "animated=true");
        assertThat(management.upload("text", null, "file name.txt")).isEqualTo(URI.create("mxc://example/id"));
        assertThat(transport.request.url().getRawQuery()).contains("filename=file%20name.txt");
        assertThat(transport.request.headers()).containsEntry("Content-Type", "application/octet-stream");
        management.upload("server", "id", "text", "text/plain", null);
        assertThat(transport.request.method().name()).isEqualTo("PUT");
        assertThat(management.upload(new byte[] { 1, 2 }, "image/png", null)).isEqualTo(URI.create("mxc://example/id"));
        management.upload("server", "id", new byte[] { 3 }, null, "image.bin");
        assertThat(transport.request.binaryBody()).containsExactly((byte) 3);
        assertThat(transport.request.headers()).containsEntry("Content-Type", "application/octet-stream");
        assertThatThrownBy(() -> management.thumbnail("example.org", "id", 0, 5, "crop", null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void mapsFailuresFromResponseEndpoints() {
        MediaManagementImpl management = management();
        failWithForbidden();
        assertThatThrownBy(management::getConfig).isInstanceOf(ForbiddenMatrixException.class);
        assertThatThrownBy(() -> management.download("server", "id", null))
                .isInstanceOf(ForbiddenMatrixException.class);
        assertThatThrownBy(() -> management.previewUrl("https://example.org", null))
                .isInstanceOf(ForbiddenMatrixException.class);
        assertThatThrownBy(management::createContent).isInstanceOf(ForbiddenMatrixException.class);
        assertThatThrownBy(() -> management.upload("text", null, null)).isInstanceOf(ForbiddenMatrixException.class);
        assertThatThrownBy(() -> management.upload(new byte[] { 1 }, null, null))
                .isInstanceOf(ForbiddenMatrixException.class);
    }
}
