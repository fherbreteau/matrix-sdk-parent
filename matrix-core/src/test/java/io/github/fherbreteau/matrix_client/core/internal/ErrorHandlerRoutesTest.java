package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.AdditionalAuthenticationRequiredMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.ConflictMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.InvalidRequestMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.NotFoundMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RateLimitMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.ResponseMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.UnauthorizedMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationResponse;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;

class ErrorHandlerRoutesTest {
    @Test
    void mapsErrorResponsesWithoutDecodableBodyToResponseException() {
        ErrorHandler handler = new ErrorHandler(codec(null, null));

        MatrixException exception = handler.handleException(new Response(503, Map.of(), null));

        assertThat(exception).isInstanceOf(ResponseMatrixException.class);
        assertThat(((ResponseMatrixException) exception).httpStatus()).isEqualTo(503);
        assertThat(exception.getCode()).isNull();
        assertThat(exception.getError()).isNull();
    }

    @Test
    void classifiesStatusCodesAndRetryAfterValues() {
        ErrorHandler handler = new ErrorHandler(codec(new ErrorBody("M_UNKNOWN", "error", null), null));

        assertThat(handler.handleException(new Response(403, Map.of(), "error")))
                .isInstanceOf(ForbiddenMatrixException.class);
        assertThat(handler.handleException(new Response(404, Map.of(), "error")))
                .isInstanceOf(NotFoundMatrixException.class);
        assertThat(handler.handleException(new Response(401, Map.of(), "error")))
                .isInstanceOf(UnauthorizedMatrixException.class);
        assertThat(handler.handleException(new Response(400, Map.of(), "error")))
                .isInstanceOf(InvalidRequestMatrixException.class);
        assertThat(handler.handleException(new Response(409, Map.of(), "error")))
                .isInstanceOf(ConflictMatrixException.class);
        assertThat(
                ((ResponseMatrixException) handler.handleException(new Response(418, Map.of(), "error"))).httpStatus())
                .isEqualTo(418);
        assertThat(((RateLimitMatrixException) handler
                .handleException(new Response(429, Map.of("Retry-After", "3"), "error"))).retryAfterMs())
                .isEqualTo(3000);
        assertThat(((RateLimitMatrixException) handler
                .handleException(new Response(429, Map.of("Retry-After", "not a date"), "error"))).retryAfterMs())
                .isZero();
        assertThat(((RateLimitMatrixException) handler.handleException(new Response(429, Map.of(), "error")))
                .retryAfterMs()).isZero();
    }

    @Test
    void classifiesMatrixCodesBeforeStatuses() {
        assertThat(new ErrorHandler(codec(new ErrorBody("M_FORBIDDEN", "denied", null), null))
                .handleException(new Response(400, Map.of(), "error"))).isInstanceOf(ForbiddenMatrixException.class);
        assertThat(new ErrorHandler(codec(new ErrorBody("M_UNKNOWN_TOKEN", "expired", null), null))
                .handleException(new Response(400, Map.of(), "error"))).isInstanceOf(UnauthorizedMatrixException.class);
        assertThat(new ErrorHandler(codec(new ErrorBody("M_MISSING_TOKEN", "missing", null), null))
                .handleException(new Response(400, Map.of(), "error"))).isInstanceOf(UnauthorizedMatrixException.class);
    }

    @Test
    void handlesInteractiveAuthenticationRoutesAndNotFoundFallback() {
        AuthenticationResponse auth = new AuthenticationResponse(null, "M_FORBIDDEN", "denied", List.of(), null, "s");
        ErrorHandler handler = new ErrorHandler(codec(new ErrorBody("M_LIMIT_EXCEEDED", "limited", null), auth));

        assertThat(handler.handleUIAException(new Response(400, Map.of(), "error")))
                .isInstanceOf(InvalidRequestMatrixException.class);
        assertThat(handler.handleUIAException(new Response(401, Map.of(), "error")))
                .isInstanceOf(AdditionalAuthenticationRequiredMatrixException.class);
        assertThat(handler.handleUIAException(new Response(403, Map.of(), "error")))
                .isInstanceOf(ForbiddenMatrixException.class);
        assertThat(handler.handleUIAException(new Response(404, Map.of(), "error")))
                .isInstanceOf(NotFoundMatrixException.class);
        assertThat(handler.handleUIAException(new Response(409, Map.of(), "error")))
                .isInstanceOf(ConflictMatrixException.class);
        assertThat(((ResponseMatrixException) handler.handleUIAException(new Response(500, Map.of(), "error")))
                .httpStatus()).isEqualTo(500);
        assertThat(((RateLimitMatrixException) handler.handleUIAException(new Response(429, Map.of(), "error")))
                .retryAfterMs()).isZero();
        assertThat(handler.handleNotFound(new Response(404, Map.of(), "error"), "fallback")).isEqualTo("fallback");
        Response response = new Response(400, Map.of(), "error");
        assertThatThrownBy(() -> handler.handleNotFound(response, "fallback"))
                .isInstanceOf(RateLimitMatrixException.class);
    }

    private static JsonCodec codec(ErrorBody error, AuthenticationResponse authentication) {
        return new JsonCodec() {
            @Override
            public <T> T deserialize(String json, Class<T> type) {
                return type.cast(type == ErrorBody.class ? error : authentication);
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
}
