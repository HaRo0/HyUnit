package net.haro0.hytale.hyunit.testkit.units;

/**
 * Why a client is leaving, for {@link net.haro0.hytale.hyunit.testkit.player.BotSession}.
 *
 * <p>"Client" is redundant on a bot facade, and what the four values describe is a departure, so the
 * protocol's {@code ClientDisconnectReason} reads as {@code LeaveReason} here. It sits beside
 * {@link DisconnectKind} in one signature, where reason and kind are exactly the distinction the two
 * parameters draw.
 */
public enum LeaveReason {

    /** The player chose to leave. */
    PLAYER_LEAVE(0),

    /** The player abandoned the connection before it finished. */
    PLAYER_ABORT(1),

    /** The user quit out, rather than the player leaving the world. */
    USER_LEAVE(2),

    /** The client crashed. */
    CRASH(3);

    private final int wireValue;

    LeaveReason(int wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * The value this reason takes on the wire.
     *
     * @return the wire value
     */
    public int wireValue() {
        return wireValue;
    }
}
