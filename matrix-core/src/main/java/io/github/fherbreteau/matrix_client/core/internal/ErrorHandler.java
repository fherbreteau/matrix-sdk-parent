package io.github.fherbreteau.matrix_client.core.internal;

import static java.lang.System.Logger.Level.DEBUG;

import java.math.BigInteger;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.AdditionalAuthenticationRequiredMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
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

public class ErrorHandler {

    private static final DateTimeFormatter HTTP_DATE_FORMATTER = DateTimeFormatter
            .ofPattern("EEE, dd MMM yyyy HH:mm:ss 'GMT'").withZone(ZoneOffset.UTC).withLocale(Locale.US);

    private static final System.Logger LOGGER = System.getLogger(ErrorHandler.class.getName());

    private final JsonCodec codec;

    public ErrorHandler(JsonCodec codec) {
        this.codec = codec;
    }

    public MatrixException handleException(Response response) {
        ErrorBody body = decodeErrorBody(response);
        String errcode = body.errcode();
        UnknownValues.errorCode(errcode);
        String error = body.error();
        if ("M_LIMIT_EXCEEDED".equals(errcode) || response.statusCode() == 429) {
            return rateLimitException(errcode, error, body.retry_after_ms(), response);
        }
        if ("M_FORBIDDEN".equals(errcode) || response.statusCode() == 403) {
            return new ForbiddenMatrixException(errcode, error);
        }
        if ("M_NOT_FOUND".equals(errcode) || response.statusCode() == 404) {
            return new NotFoundMatrixException(errcode, error);
        }
        if ("M_UNKNOWN_TOKEN".equals(errcode) || "M_MISSING_TOKEN".equals(errcode) || response.statusCode() == 401) {
            return new UnauthorizedMatrixException(errcode, error);
        }
        if (response.statusCode() == 400) {
            return new InvalidRequestMatrixException(errcode, error);
        }
        if (response.statusCode() == 409) {
            return new ConflictMatrixException(errcode, error);
        }
        return new ResponseMatrixException(response.statusCode(), errcode, error);
    }

    public MatrixException handleUIAException(Response response) {
        if (response.statusCode() == 429) {
            ErrorBody errorBody = decodeErrorBody(response);
            return rateLimitException(errorBody.errcode(), errorBody.error(), errorBody.retry_after_ms(), response);
        }
        AuthenticationResponse body;
        try {
            body = codec.deserialize(response.body(), AuthenticationResponse.class);
        } catch (RuntimeException e) {
            // A plain error body has no flows: the error is not about authentication stages.
            LOGGER.log(DEBUG, "Not a User-Interactive Authentication response", e);
            return handleException(response);
        }
        UnknownValues.errorCode(body.errcode());
        switch (response.statusCode()) {
        case 400:
            return new InvalidRequestMatrixException(body.errcode(), body.error());
        case 401:
            return new AdditionalAuthenticationRequiredMatrixException(body);
        case 403:
            return new ForbiddenMatrixException(body.errcode(), body.error());
        case 404:
            return new NotFoundMatrixException(body.errcode(), body.error());
        case 409:
            return new ConflictMatrixException(body.errcode(), body.error());
        default:
            return new ResponseMatrixException(response.statusCode(), body.errcode(), body.error());

        }
    }

    public <T> T handleNotFound(Response response, T defaultValue) {
        if (response.isNotFound()) {
            return defaultValue;
        }
        throw handleException(response);
    }

    private ErrorBody decodeErrorBody(Response response) {
        ErrorBody body = codec.deserialize(response.body(), ErrorBody.class);
        return body != null ? body : new ErrorBody(null, null, null);
    }

    /**
     * Returns the delay given by a rate-limited response, or zero when it gives none.
     *
     * @throws CodecMatrixException if {@code retry_after_ms} is negative
     */
    long retryDelay(Response response) {
        Long retryAfterMs = null;
        try {
            retryAfterMs = decodeErrorBody(response).retry_after_ms();
        } catch (RuntimeException e) {
            // A proxy may answer without a Matrix error body: the header still applies.
            LOGGER.log(DEBUG, "Could not decode the rate-limit response", e);
        }
        return retryDelay(retryAfterMs, response);
    }

    private long retryDelay(Long retryAfterMs, Response response) {
        if (retryAfterMs != null && retryAfterMs < 0) {
            throw CodecMatrixException.deserializationException("retry_after_ms must not be negative");
        }
        return retryAfterMs != null ? retryAfterMs : parseRetryAfter(response.getHeader("Retry-After"));
    }

    private RateLimitMatrixException rateLimitException(String errcode, String error, Long retryAfterMs,
            Response response) {
        return new RateLimitMatrixException(errcode, error, retryDelay(retryAfterMs, response));
    }

    private long parseRetryAfter(String retryAfter) {
        if (retryAfter == null || retryAfter.isBlank()) {
            return 0L;
        }
        Instant now = Instant.now();
        String value = retryAfter.trim();

        // Delta-seconds are converted to milliseconds, saturating at the largest representable delay.
        if (value.chars().allMatch(character -> character >= '0' && character <= '9')) {
            BigInteger seconds = new BigInteger(value);
            BigInteger maximumSeconds = BigInteger.valueOf(Long.MAX_VALUE / 1000L);
            return seconds.compareTo(maximumSeconds) > 0 ? Long.MAX_VALUE : seconds.longValue() * 1000L;
        }

        // HTTP dates are measured from the current instant.
        try {
            Instant retryDate = ZonedDateTime.parse(value, HTTP_DATE_FORMATTER).toInstant();
            long delayMillis = Duration.between(now, retryDate).toMillis();
            return Math.max(delayMillis, 0L);
        } catch (DateTimeParseException e) {
            return 0;
        }
    }
}
