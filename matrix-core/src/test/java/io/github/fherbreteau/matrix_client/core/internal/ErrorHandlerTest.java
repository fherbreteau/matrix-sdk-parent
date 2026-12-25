package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.RateLimitMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.exception.NotFoundMatrixException;

class ErrorHandlerTest {

    @Test
    void usesRetryAfterMillisecondsFromErrorBody() {
        JsonCodec codec = new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return type.cast(new ErrorBody("M_LIMIT_EXCEEDED", "Limited", 1250L));
            }

            @Override
            public <T> T deserialize(String json, TypeRef<T> type) {
                return null;
            }

            @Override
            public <T> String serialize(T value) {
                throw new UnsupportedOperationException();
            }
        };
        ErrorHandler handler = new ErrorHandler(codec);

        RateLimitMatrixException exception = (RateLimitMatrixException) handler
                .handleException(new Response(429, Map.of(), "error"));

        assertThat(exception.retryAfterMs()).isEqualTo(1250L);
    }

    @Test
    void parsesRetryAfterAtAndBeyondMillisecondBoundary() {
        ErrorHandler handler = new ErrorHandler(codec(new ErrorBody("M_LIMIT_EXCEEDED", "Limited", null)));

        assertThat(retryAfter(handler, "9223372036854775")).isEqualTo(9_223_372_036_854_775_000L);
        assertThat(retryAfter(handler, "9223372036854776")).isEqualTo(Long.MAX_VALUE);
        assertThat(retryAfter(handler, "999999999999999999999999999999999999999999999999999999"))
                .isEqualTo(Long.MAX_VALUE);
        assertThat(retryAfter(handler, "not a date")).isZero();
        assertThat(retryAfter(handler, "Thu, 01 Jan 1970 00:00:00 GMT")).isZero();
    }

    @Test
    void rejectsNegativeRetryDelayFromErrorBody() {
        ErrorHandler handler = new ErrorHandler(codec(new ErrorBody("M_LIMIT_EXCEEDED", "Limited", -1L)));

        Response response = new Response(429, Map.of(), "error");
        assertThatThrownBy(() -> handler.handleException(response))
                .isInstanceOfSatisfying(CodecMatrixException.class,
                        exception -> assertThat(exception.getCode()).isEqualTo("SDK_BAD_RESPONSE"))
                .hasMessageContaining("retry_after_ms must not be negative");
    }

    @Test
    void preservesZeroAndMaximumNonNegativeRetryDelayFromErrorBody() {
        ErrorHandler zeroHandler = new ErrorHandler(codec(new ErrorBody("M_LIMIT_EXCEEDED", "Limited", 0L)));
        ErrorHandler maximumHandler = new ErrorHandler(
                codec(new ErrorBody("M_LIMIT_EXCEEDED", "Limited", Long.MAX_VALUE)));

        assertThat(((RateLimitMatrixException) zeroHandler.handleException(new Response(429, Map.of(), "error")))
                .retryAfterMs()).isZero();
        assertThat(((RateLimitMatrixException) maximumHandler.handleException(new Response(429, Map.of(), "error")))
                .retryAfterMs()).isEqualTo(Long.MAX_VALUE);
    }

    private static long retryAfter(ErrorHandler handler, String value) {
        return ((RateLimitMatrixException) handler
                .handleException(new Response(429, Map.of("Retry-After", value), "error"))).retryAfterMs();
    }

    private static JsonCodec codec(ErrorBody error) {
        return new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return type.cast(error);
            }

            @Override
            public <T> T deserialize(String json, TypeRef<T> type) {
                return null;
            }

            @Override
            public <T> String serialize(T value) {
                throw new UnsupportedOperationException();
            }
        };
    }

    @Test
    void classifiesMatrixErrorCodeBeforeHttpStatus() {
        JsonCodec codec = new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return type.cast(new ErrorBody("M_NOT_FOUND", "Missing", null));
            }

            @Override
            public <T> T deserialize(String json, TypeRef<T> type) {
                return null;
            }

            @Override
            public <T> String serialize(T value) {
                throw new UnsupportedOperationException();
            }
        };
        ErrorHandler handler = new ErrorHandler(codec);

        assertThat(handler.handleException(new Response(400, Map.of(), "error")))
                .isInstanceOf(NotFoundMatrixException.class);
    }
}
