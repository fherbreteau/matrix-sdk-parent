package io.github.fherbreteau.matrix_client.core.internal;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.AdditionalAuthenticationRequiredException;
import io.github.fherbreteau.matrix_client.core.exception.ConflictMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.InvalidRequestMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.NotFoundMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RateLimitMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.ResponseMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.UnauthorizedMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationResponse;

public class ErrorHandler {

    private static final DateTimeFormatter HTTP_DATE_FORMATTER = DateTimeFormatter
            .ofPattern("EEE, dd MMM yyyy HH:mm:ss 'GMT'").withZone(ZoneOffset.UTC).withLocale(Locale.US);

    private final JsonCodec codec;

    public ErrorHandler(JsonCodec codec) {
        this.codec = codec;
    }

    public MatrixException handleException(HttpResponse response) {
        ErrorBody body = codec.deserialize(response.body(), ErrorBody.class);
        String errcode = body.errcode();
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

    public MatrixException handleUIAException(HttpResponse response) {
        if (response.statusCode() == 429) {
            ErrorBody errorBody = codec.deserialize(response.body(), ErrorBody.class);
            return rateLimitException(errorBody.errcode(), errorBody.error(), errorBody.retry_after_ms(), response);
        }
        AuthenticationResponse body = codec.deserialize(response.body(), AuthenticationResponse.class);
        switch (response.statusCode()) {
        case 400:
            return new InvalidRequestMatrixException(body.errcode(), body.error());
        case 401:
            return new AdditionalAuthenticationRequiredException(body);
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

    public <T> T handleNotFound(HttpResponse response, T defaultValue) throws MatchException {
        if (response.isNotFound()) {
            return defaultValue;
        }
        throw handleException(response);
    }

    private RateLimitMatrixException rateLimitException(String errcode, String error, Long retryAfterMs,
            HttpResponse response) {
        long retryDelay = retryAfterMs != null ? retryAfterMs : parseRetryAfter(response.getHeader("Retry-After"));
        return new RateLimitMatrixException(errcode, error, retryDelay);
    }

    private long parseRetryAfter(String retryAfter) {
        if (retryAfter == null || retryAfter.isBlank()) {
            return 0L;
        }
        Instant now = Instant.now();
        String value = retryAfter.trim();

        // Cas 1 : délai en secondes -> conversion directe en millisecondes
        if (value.chars().allMatch(Character::isDigit)) {
            return Long.parseLong(value) * 1000L;
        }

        // Cas 2 : date HTTP -> différence avec l'instant de référence
        try {
            Instant retryDate = ZonedDateTime.parse(value, HTTP_DATE_FORMATTER).toInstant();
            long delayMillis = Duration.between(now, retryDate).toMillis();
            return Math.max(delayMillis, 0L); // date déjà passée -> pas d'attente
        } catch (DateTimeParseException e) {
            return 0;
        }
    }
}
