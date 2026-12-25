package io.github.fherbreteau.matrix_client.core.transport;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Body presence and text decoding rules shared by every {@link Transport} implementation.
 *
 * <p>
 * These rules have no single Matrix specification counterpart. Matrix JSON is always UTF-8.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#api-standards API standards
 */
public final class ResponseBodies {

    private ResponseBodies() {
    }

    /**
     * Returns the binary body of a buffered response: {@code null} when the status forbids a body (1xx, 204 and 304),
     * otherwise the received bytes, empty for a zero-length body.
     *
     * @param statusCode HTTP status code
     * @param bytes      received bytes, or {@code null} if the client library reports no body
     * @return the body to expose in {@link Response#binaryBody()}
     */
    @SuppressWarnings("java:S1168") // null means an absent body, which differs from an empty one
    public static byte[] binary(int statusCode, byte[] bytes) {
        if (statusCode < 200 || statusCode == 204 || statusCode == 304) {
            return null;
        }
        return bytes == null ? new byte[0] : bytes;
    }

    /**
     * Returns the textual body of a buffered response.
     *
     * <p>
     * JSON is decoded as UTF-8. Other textual media types use their declared charset, or UTF-8 when it is absent,
     * invalid or unsupported. Without a media type, the body is text only if it is valid UTF-8.
     *
     * @param contentType value of the {@code Content-Type} header, or {@code null}
     * @param bytes       received bytes, or {@code null}
     * @return the decoded text, or {@code null} if the body is absent, empty or not textual
     */
    public static String text(String contentType, byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        if (contentType == null || contentType.isBlank()) {
            return strictUtf8(bytes);
        }
        String[] parts = contentType.split(";");
        String type = parts[0].trim().toLowerCase(Locale.ROOT);
        if (type.equals("application/json") || type.endsWith("+json")) {
            return new String(bytes, StandardCharsets.UTF_8);
        }
        if (type.startsWith("text/") || type.equals("application/xml") || type.endsWith("+xml")
                || type.equals("application/javascript") || type.equals("application/x-www-form-urlencoded")) {
            return new String(bytes, charset(parts));
        }
        return null;
    }

    private static Charset charset(String[] parts) {
        for (int i = 1; i < parts.length; i++) {
            String[] parameter = parts[i].split("=", 2);
            if (parameter.length == 2 && parameter[0].trim().equalsIgnoreCase("charset")) {
                try {
                    return Charset.forName(parameter[1].trim().replace("\"", ""));
                } catch (IllegalArgumentException e) {
                    return StandardCharsets.UTF_8;
                }
            }
        }
        return StandardCharsets.UTF_8;
    }

    private static String strictUtf8(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            return null;
        }
    }
}
