package io.github.fherbreteau.matrix_client.core.internal.model;

public record ErrorBody(String errcode, String error, Long retry_after_ms) {

}
