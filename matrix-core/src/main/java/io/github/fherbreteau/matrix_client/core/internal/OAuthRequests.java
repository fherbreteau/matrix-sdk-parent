package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.Map;
import java.util.stream.Collectors;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.ResponseMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.OAuthErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.model.auth.OAuthTokenResponse;

/** Requests and responses shared by the OAuth 2.0 endpoints. */
final class OAuthRequests {

    static final String ERROR = "SDK_OAUTH_ERROR";
    static final String CLIENT_ID = "client_id";
    static final String GRANT_TYPE = "grant_type";
    static final String REFRESH_TOKEN = "refresh_token";

    private OAuthRequests() {
    }

    static Request form(URI endpoint, Map<String, String> parameters) {
        return new Request(Method.POST, endpoint, Map.of("Content-Type", "application/x-www-form-urlencoded"),
                encode(parameters));
    }

    static String encode(Map<String, String> parameters) {
        return parameters.entrySet().stream().map(entry -> UriBuilder.encodeQueryParamPart(entry.getKey()) + "="
                + UriBuilder.encodeQueryParamPart(entry.getValue())).collect(Collectors.joining("&"));
    }

    static OAuthTokenResponse tokens(JsonCodec codec, Response response) {
        OAuthTokenResponse tokens = codec.deserialize(response.body(), OAuthTokenResponse.class);
        if (tokens == null || tokens.accessToken() == null) {
            throw new MatrixException(ERROR, "The token endpoint returned no access token");
        }
        return tokens;
    }

    /** Returns the OAuth 2.0 error of a response, or {@code null} when its body holds none. */
    static OAuthErrorBody errorBody(JsonCodec codec, Response response) {
        if (response.body() == null || response.body().isBlank()) {
            return null;
        }
        try {
            OAuthErrorBody body = codec.deserialize(response.body(), OAuthErrorBody.class);
            return body == null || body.error() == null ? null : body;
        } catch (RuntimeException notJson) {
            return null;
        }
    }

    static MatrixException failure(JsonCodec codec, Response response) {
        if (response.statusCode() == 429) {
            return new ErrorHandler(codec).handleException(response);
        }
        OAuthErrorBody body = errorBody(codec, response);
        if (body == null) {
            return new ResponseMatrixException(response.statusCode(), ERROR,
                    "The authorization server answered " + response.statusCode());
        }
        return new ResponseMatrixException(response.statusCode(), body.error(), body.errorDescription());
    }
}
