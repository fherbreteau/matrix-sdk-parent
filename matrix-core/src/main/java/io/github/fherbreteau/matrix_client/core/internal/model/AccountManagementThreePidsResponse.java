package io.github.fherbreteau.matrix_client.core.internal.model;

import java.util.List;

import io.github.fherbreteau.matrix_client.model.account.ThirdPartyIdentifier;

public record AccountManagementThreePidsResponse(List<ThirdPartyIdentifier> threepids) {
}
