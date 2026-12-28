package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;

final class UriBuilder {
    private final String baseUri;
    private final List<String> pathSegments = new ArrayList<>();
    private boolean trailingSlash;
    private final Map<String, Object> queryParameters = new LinkedHashMap<>();

    private UriBuilder(String baseUri) {
        if (baseUri == null || baseUri.isBlank()) {
            throw new MatrixException("SDK_URI", "Base URI cannot be null or empty");
        }
        this.baseUri = baseUri.replaceAll("/+$", "");
    }

    static UriBuilder fromBase(URI baseUri) {
        return new UriBuilder(baseUri.toString());
    }

    UriBuilder path(String template, Object... values) {
        if (template == null || template.isBlank()) {
            throw new MatrixException("SDK_URI", "Path template cannot be null or empty");
        }
        // Part of the path of some endpoints, such as /pushrules/
        trailingSlash = template.endsWith("/");
        int valueIndex = 0;
        String[] segments = template.split("/", -1);
        for (int segmentIndex = 0; segmentIndex < segments.length; segmentIndex++) {
            String segment = segments[segmentIndex];
            if (segment.isEmpty()) {
                continue;
            }
            StringBuilder encodedSegment = new StringBuilder();
            int index = 0;
            while (index < segment.length()) {
                int open = segment.indexOf('{', index);
                if (open == -1) {
                    encodedSegment.append(encodePathSegment(segment.substring(index)));
                    break;
                }
                int close = segment.indexOf('}', open);
                if (close == -1) {
                    throw new MatrixException("SDK_URI", "Unclosed placeholder in template: " + template);
                }
                encodedSegment.append(encodePathSegment(segment.substring(index, open)));
                if (valueIndex >= values.length) {
                    throw new MatrixException("SDK_URI",
                            "Not enough values for the placeholders in template: " + template);
                }
                Object value = values[valueIndex++];
                if (value == null) {
                    throw new MatrixException("SDK_URI",
                            "Null value provided for placeholder '" + segment.substring(open + 1, close) + "'");
                }
                encodedSegment.append(encodePathSegment(value.toString()));
                index = close + 1;
            }
            pathSegments.add(encodedSegment.toString());
        }
        if (valueIndex < values.length) {
            throw new MatrixException("SDK_URI", "Too many values supplied for template: " + template);
        }
        return this;
    }

    UriBuilder queryParam(String name, Object value) {
        if (name == null || name.isBlank()) {
            throw new MatrixException("SDK_URI", "Query parameter name cannot be null or empty");
        }
        if (value != null) {
            queryParameters.put(name, value);
        }
        return this;
    }

    URI build() {
        StringBuilder sb = new StringBuilder(baseUri);

        if (!pathSegments.isEmpty()) {
            sb.append('/').append(String.join("/", pathSegments));
            if (trailingSlash) {
                sb.append('/');
            }
        }

        if (!queryParameters.isEmpty()) {
            sb.append('?').append(encodeQueryParams());
        }

        return URI.create(sb.toString());
    }

    private String encodeQueryParams() {
        return queryParameters.entrySet().stream().map(this::encodeQueryParam).collect(Collectors.joining("&"));
    }

    private String encodeQueryParam(Map.Entry<String, Object> entry) {
        String name = encodeQueryParamPart(entry.getKey());
        Object value = entry.getValue();

        if (value == null) {
            return name; // valueless parameter
        }
        if (value instanceof List<?> list) {
            return list.stream().map(v -> name + "=" + encodeQueryParamPart(String.valueOf(v)))
                    .collect(Collectors.joining("&"));
        }
        return name + "=" + encodeQueryParamPart(String.valueOf(value));
    }

    private static String encodePathSegment(String segment) {
        return URLEncoder.encode(segment, StandardCharsets.UTF_8).replace("+", "%20");
    }

    static String encodeQueryParamPart(String part) {
        return URLEncoder.encode(part, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
