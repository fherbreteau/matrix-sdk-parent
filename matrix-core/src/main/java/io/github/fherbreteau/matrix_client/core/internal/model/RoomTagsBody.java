package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.account.Tag;

public record RoomTagsBody(Map<String, Tag> tags) {

}
