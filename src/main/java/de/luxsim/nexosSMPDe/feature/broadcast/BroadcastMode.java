package de.luxsim.nexosSMPDe.feature.broadcast;

public enum BroadcastMode {
    CHAT("chat"),
    TITLE("title"),
    ACTIONBAR("actionbar");

    private final String input;

    BroadcastMode(String input) {
        this.input = input;
    }

    public String getInput() {
        return input;
    }

    public static BroadcastMode fromInput(String input) {
        for (BroadcastMode value : values()) {
            if (value.input.equalsIgnoreCase(input)) {
                return value;
            }
        }
        return null;
    }
}
