package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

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
