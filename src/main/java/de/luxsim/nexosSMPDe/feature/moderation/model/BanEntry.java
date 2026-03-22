package de.luxsim.nexosSMPDe.feature.moderation.model;

import java.util.UUID;

public record BanEntry(
        UUID playerUuid,
        String playerName,
        boolean active,
        String reason,
        String actor,
        long banAt,
        long banUntil
) {
}
