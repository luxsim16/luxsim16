package de.luxsim.nexosSMPDe.feature.broadcast;

public record BroadcastRequest(BroadcastMode mode, String announcer, String message) {
}
