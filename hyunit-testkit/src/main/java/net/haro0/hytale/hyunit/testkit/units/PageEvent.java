package net.haro0.hytale.hyunit.testkit.units;

/**
 * What happened on a server-defined UI page, for
 * {@link net.haro0.hytale.hyunit.testkit.player.BotUi}.
 *
 * <p>"Custom" in the protocol's spelling describes the page rather than the event, and the facade
 * already scopes it, so it is dropped here.
 */
public enum PageEvent {

    /** The page was acknowledged. */
    ACKNOWLEDGE(0),

    /** The page sent data back. */
    DATA(1),

    /** The page was dismissed. */
    DISMISS(2);

    private final int wireValue;

    PageEvent(int wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * The value this event takes on the wire.
     *
     * @return the wire value
     */
    public int wireValue() {
        return wireValue;
    }
}
