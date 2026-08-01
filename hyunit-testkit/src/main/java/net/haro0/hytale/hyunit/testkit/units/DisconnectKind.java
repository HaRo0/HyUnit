package net.haro0.hytale.hyunit.testkit.units;

/**
 * Whether a departure was orderly, for {@link net.haro0.hytale.hyunit.testkit.player.BotSession}.
 *
 * <p>Sits beside {@link LeaveReason} in one signature, which is why it is a kind rather than a
 * second reason.
 */
public enum DisconnectKind {

    /** The connection was closed in an orderly way. */
    DISCONNECT(0),

    /** The connection died. */
    CRASH(1);

    private final int wireValue;

    DisconnectKind(int wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * The value this kind takes on the wire.
     *
     * @return the wire value
     */
    public int wireValue() {
        return wireValue;
    }
}
