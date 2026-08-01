package net.haro0.hytale.hyunit.testkit.units;

/**
 * Whether a button went down or came up, for
 * {@link net.haro0.hytale.hyunit.testkit.player.BotInteraction}.
 *
 * <p>Mirrors the protocol enum so that a test names no packet type. Each constant carries the value
 * it takes on the wire.
 */
public enum ButtonState {

    /** The button went down. */
    PRESSED(0),

    /** The button came up. */
    RELEASED(1);

    private final int wireValue;

    ButtonState(int wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * The value this state takes on the wire.
     *
     * @return the wire value
     */
    public int wireValue() {
        return wireValue;
    }
}
