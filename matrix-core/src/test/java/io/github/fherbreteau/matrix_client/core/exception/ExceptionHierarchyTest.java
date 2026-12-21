package io.github.fherbreteau.matrix_client.core.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.model.auth.AuthenticationResponse;

class ExceptionHierarchyTest {

    @Test
    void localExceptionsExtendMatrixExceptionWithoutHttpStatus() {
        assertThat(new TransportMatrixException("failed", new IOException("down"))).isInstanceOf(MatrixException.class)
                .isNotInstanceOf(ResponseMatrixException.class)
                .satisfies(e -> assertThat(e.getCode()).isEqualTo("SDK_TRANSPORT"));
        assertThat(CodecMatrixException.deserializationException("bad", new IOException("bad json")))
                .isNotInstanceOf(ResponseMatrixException.class)
                .satisfies(e -> assertThat(e.getCode()).isEqualTo("SDK_BAD_RESPONSE"));
        assertThat(CodecMatrixException.serializationException("bad")).isNotInstanceOf(ResponseMatrixException.class)
                .satisfies(e -> assertThat(e.getCode()).isEqualTo("M_BAD_JSON"));
        assertThat(new RoomUpgradeRequiredMatrixException("11")).isNotInstanceOf(ResponseMatrixException.class)
                .satisfies(e -> assertThat(e.getCode()).isEqualTo("SDK_ROOM_UPGRADE_REQUIRED"));
        assertThat(new UnsupportedServerMatrixException("1.5")).isNotInstanceOf(ResponseMatrixException.class)
                .satisfies(e -> assertThat(e.getCode()).isEqualTo("SDK_UNSUPPORTED_SERVER"));
    }

    @Test
    void responseExceptionsCarryHttpStatusThroughResponseMatrixException() {
        assertThat(new InvalidRequestMatrixException("M_UNKNOWN", "bad")).isInstanceOf(ResponseMatrixException.class)
                .satisfies(e -> {
                    assertThat(((ResponseMatrixException) e).httpStatus()).isEqualTo(400);
                    assertThat(e.getCode()).isEqualTo("M_UNKNOWN");
                });
        assertThat(new UnauthorizedMatrixException("M_UNKNOWN_TOKEN", "expired"))
                .isInstanceOf(ResponseMatrixException.class)
                .satisfies(e -> assertThat(((ResponseMatrixException) e).httpStatus()).isEqualTo(401));
        assertThat(new ForbiddenMatrixException("M_FORBIDDEN", "denied")).isInstanceOf(ResponseMatrixException.class)
                .satisfies(e -> assertThat(((ResponseMatrixException) e).httpStatus()).isEqualTo(403));
        assertThat(new NotFoundMatrixException("M_NOT_FOUND", "missing")).isInstanceOf(ResponseMatrixException.class)
                .satisfies(e -> assertThat(((ResponseMatrixException) e).httpStatus()).isEqualTo(404));
        assertThat(new ConflictMatrixException("M_UNKNOWN", "conflict")).isInstanceOf(ResponseMatrixException.class)
                .satisfies(e -> assertThat(((ResponseMatrixException) e).httpStatus()).isEqualTo(409));
        assertThat(new RateLimitMatrixException("M_LIMIT_EXCEEDED", "slow", 1000L))
                .isInstanceOf(ResponseMatrixException.class)
                .satisfies(e -> assertThat(((ResponseMatrixException) e).httpStatus()).isEqualTo(429));
        assertThat(new ResponseMatrixException(418, "M_UNKNOWN", "teapot"))
                .satisfies(e -> assertThat(e.httpStatus()).isEqualTo(418));
    }

    @Test
    void uiaExceptionFollowsNamingConventionAndKeepsResponseStatus() {
        AuthenticationResponse response = new AuthenticationResponse(List.of("m.login.password"), "M_UNAUTHORIZED",
                "more auth needed", List.of(), Map.of(), "session-1");

        AdditionalAuthenticationRequiredMatrixException exception = new AdditionalAuthenticationRequiredMatrixException(
                response);

        assertThat(exception).isInstanceOf(UnauthorizedMatrixException.class);
        assertThat(exception.httpStatus()).isEqualTo(401);
        assertThat(exception.getCode()).isEqualTo("M_UNAUTHORIZED");
        assertThat(exception.session()).isEqualTo("session-1");
        assertThat(exception.completed()).containsExactly("m.login.password");
    }
}
