package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.MediaDownload;
import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.ResponseMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.UnsupportedStreamingMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.internal.model.ContentUriResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.MediaConfigResponse;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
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

    private final StreamingTransportTester streaming = new StreamingTransportTester();

    private MediaManagementImpl streamingManagement() {
        return new MediaManagementImpl(BASE_URI, streaming, codec, authentication);
    }

    @Test
    void streamsDownloadsAndThumbnails() throws IOException {
        StreamingTransportTester.Body body = streaming.answer(200, "media");
        streaming.answer(200, "media");
        streaming.answer(200, "media");
        MediaManagementImpl management = streamingManagement();

        try (MediaDownload download = management.downloadStream("example.org", "id", false, Duration.ofSeconds(5))) {
            assertThat(download.contentType()).isEqualTo("application/json");
            assertThat(download.contentDisposition()).isNull();
            assertThat(body.closed).isFalse();
            assertThat(new String(download.content().readAllBytes(), StandardCharsets.UTF_8)).isEqualTo("media");
        }
        assertThat(body.closed).isTrue();
        assertThat(streaming.requests.getLast().url().getRawQuery()).isEqualTo("allow_remote=false&timeout_ms=5000");

        management.downloadStream("example.org", "id", "a file.txt", null, null).close();
        assertThat(streaming.requests.getLast().url().getRawPath())
                .isEqualTo("/_matrix/client/v1/media/download/example.org/id/a%20file.txt");
        assertThat(streaming.requests.getLast().url().getRawQuery()).isNull();

        management.thumbnailStream("example.org", "id", 32, 64, "crop", null, true, Duration.ZERO).close();
        assertThat(streaming.requests.getLast().url().getRawQuery())
                .isEqualTo("width=32&height=64&method=crop&animated=true&timeout_ms=0");
        assertThat(streaming.bufferedRequests).isEmpty();
    }

    @Test
    void fallsBackToTheDeprecatedDownloadEndpoint() {
        codec.values.put(ErrorBody.class, new ErrorBody("M_UNRECOGNIZED", "unknown", null));
        StreamingTransportTester.Body refused = streaming.answer(404, "error");
        streaming.answer(200, "media");

        streamingManagement().downloadStream("example.org", "id", null, null).close();

        assertThat(refused.closed).isTrue();
        assertThat(streaming.requests.getLast().url().getPath()).isEqualTo("/_matrix/media/v3/download/example.org/id");
    }

    @Test
    void readsTheErrorOfAStreamedDownload() {
        codec.values.put(ErrorBody.class, new ErrorBody("M_NOT_YET_UPLOADED", "not yet", null));
        StreamingTransportTester.Body refused = streaming.answer(504, "error");
        MediaManagementImpl management = streamingManagement();

        assertThatThrownBy(() -> management.downloadStream("example.org", "id", null, Duration.ofMillis(1)))
                .isInstanceOfSatisfying(ResponseMatrixException.class, failure -> {
                    assertThat(failure.getCode()).isEqualTo("M_NOT_YET_UPLOADED");
                    assertThat(failure.httpStatus()).isEqualTo(504);
                });
        assertThat(refused.closed).isTrue();
    }

    @Test
    void streamsUploadsOnceWithoutClosingTheSource() {
        codec.values.put(ContentUriResponse.class, new ContentUriResponse(URI.create("mxc://example/id")));
        streaming.answer(200, "uploaded");
        streaming.answer(200, "uploaded");
        MediaManagementImpl management = streamingManagement();
        StreamingTransportTester.Body source = new StreamingTransportTester.Body("content");

        assertThat(management.upload(source, 7, "text/plain", "a.txt")).isEqualTo(URI.create("mxc://example/id"));
        StreamingRequest direct = streaming.requests.getLast();
        assertThat(direct.method()).isEqualTo(Method.POST);
        assertThat(direct.url().getRawQuery()).isEqualTo("filename=a.txt");
        assertThat(direct.contentLength()).isEqualTo(7);
        assertThat(direct.headers()).containsEntry("Content-Type", "text/plain");

        management.upload("server", "id", new StreamingTransportTester.Body("other"), -1, null, null);
        StreamingRequest reserved = streaming.requests.getLast();
        assertThat(reserved.method()).isEqualTo(Method.PUT);
        assertThat(reserved.url().getPath()).isEqualTo("/_matrix/media/v3/upload/server/id");
        assertThat(reserved.headers()).containsEntry("Content-Type", "application/octet-stream");

        assertThat(streaming.sentBodies).containsExactly("content", "other");
        assertThat(source.closed).isFalse();
    }

    @Test
    void reportsAStreamedUploadFailure() {
        codec.values.put(ErrorBody.class, new ErrorBody("M_TOO_LARGE", "too large", null));
        streaming.answer(413, "error");

        assertThatThrownBy(() -> streamingManagement().upload(InputStream.nullInputStream(), 0, null, null))
                .isInstanceOfSatisfying(ResponseMatrixException.class,
                        failure -> assertThat(failure.getCode()).isEqualTo("M_TOO_LARGE"));
    }

    @Test
    void refusesStreamingWithoutTransportSupportBeforeSending() {
        MediaManagementImpl management = management();
        InputStream content = InputStream.nullInputStream();

        assertThatThrownBy(() -> management.downloadStream("server", "id", null, null))
                .isInstanceOf(UnsupportedStreamingMatrixException.class);
        assertThatThrownBy(() -> management.downloadStream("server", "id", "name", null, null))
                .isInstanceOf(UnsupportedStreamingMatrixException.class);
        assertThatThrownBy(() -> management.thumbnailStream("server", "id", 1, 1, "crop", null, null, null))
                .isInstanceOf(UnsupportedStreamingMatrixException.class);
        assertThatThrownBy(() -> management.upload(content, 0, null, null))
                .isInstanceOf(UnsupportedStreamingMatrixException.class);
        assertThatThrownBy(() -> management.upload("server", "id", content, 0, null, null))
                .isInstanceOf(UnsupportedStreamingMatrixException.class);
        assertThat(transport.request).isNull();
    }

    @Test
    void rejectsInvalidStreamingArguments() {
        MediaManagementImpl management = streamingManagement();
        Duration negative = Duration.ofSeconds(-1);
        InputStream content = InputStream.nullInputStream();

        assertThatThrownBy(() -> management.downloadStream("server", "id", null, negative))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> management.thumbnailStream("server", "id", 0, 1, "crop", null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> management.upload(content, -2, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(streaming.requests).isEmpty();
    }
}
