package io.github.fherbreteau.matrix_client.model.events.message;

import java.net.URI;

/**
 * Content of an {@code m.room.message} event that references a file of the content repository: {@code m.image},
 * {@code m.file}, {@code m.audio} or {@code m.video}. Each message type has its own {@code info} object.
 * <p>
 * The file is either unencrypted, referenced by {@link #url()}, or encrypted, described by {@link #file()}; exactly one
 * of them is expected, but neither is checked since the specification only requires each one conditionally.
 * <p>
 * The {@link #body()} is a caption when {@link #filename()} is set and differs from it; otherwise it is the name of the
 * uploaded file. {@link #format()} and {@link #formattedBody()} are only used for captions.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#media-captions Media captions
 * @spec https://spec.matrix.org/v1.19/client-server-api/#sending-encrypted-attachments Sending encrypted attachments
 */
public sealed interface MediaMessage extends RoomMessage permits ImageMessage, FileMessage, AudioMessage, VideoMessage {

    /**
     * Returns the encrypted file, for a message sent in an encrypted room.
     *
     * @return the encrypted file; {@code null} if the file is not encrypted
     */
    EncryptedFile file();

    /**
     * Returns the original name of the uploaded file.
     *
     * @return the file name; {@code null} if absent, in which case {@link #body()} is the file name
     */
    String filename();

    /**
     * Returns the format of {@link #formattedBody()}, for example {@link RoomMessage#HTML_FORMAT}.
     *
     * @return the format; {@code null} if the message has no formatted caption
     */
    String format();

    /**
     * Returns the formatted version of the caption.
     *
     * @return the formatted caption; {@code null} if absent
     */
    String formattedBody();

    /**
     * Returns the {@code mxc://} URI of the unencrypted file.
     *
     * @return the URI of the file; {@code null} if the file is encrypted
     */
    URI url();

    /**
     * Returns the caption of the media, following the media caption rules: the {@link #body()} is a caption only when
     * {@link #filename()} is set and different from it.
     *
     * @return the plain text caption; {@code null} if the message has no caption
     */
    default String caption() {
        String filename = filename();
        return filename != null && !filename.equals(body()) ? body() : null;
    }

    /**
     * Returns the name of the uploaded file, following the media caption rules: {@link #filename()} when it is set,
     * otherwise {@link #body()}.
     *
     * @return the file name; {@code null} only if neither is set
     */
    default String effectiveFilename() {
        String filename = filename();
        return filename != null ? filename : body();
    }
}
