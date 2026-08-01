package net.haro0.hytale.hyunit.testkit.units;

/**
 * Which mouse button an interaction reports, for
 * {@link net.haro0.hytale.hyunit.testkit.player.BotInteraction}.
 *
 * <p>Mirrors the protocol enum so that a test names no packet type. Each constant carries the value
 * it takes on the wire, and the facade converts with the protocol enum's own {@code fromValue(int)}
 * rather than a hand-written switch.
 */
public enum MouseButton {

    /** The primary button. Breaking a block and attacking both report this. */
    LEFT(0),

    /** The wheel button. */
    MIDDLE(1),

    /** The secondary button. Using a block or a held item reports this. */
    RIGHT(2),

    /** The first extra button, where the mouse has one. */
    X1(3),

    /** The second extra button, where the mouse has one. */
    X2(4);

    private final int wireValue;

    MouseButton(int wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * The value this button takes on the wire.
     *
     * @return the wire value
     */
    public int wireValue() {
        return wireValue;
    }
}
