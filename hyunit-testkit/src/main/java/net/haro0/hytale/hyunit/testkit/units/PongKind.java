package net.haro0.hytale.hyunit.testkit.units;

/**
 * What prompted a keepalive reply, for {@link net.haro0.hytale.hyunit.testkit.player.BotSession}.
 *
 * <p>Not spelled {@code Pong}: that is the name of the packet this value travels in, and both are
 * reachable in one test file, so the bare noun would force one of them to be written out in full.
 */
public enum PongKind {

    /** Answered as soon as the bytes arrived. */
    RAW(0),

    /** Answered by the connection handler. */
    DIRECT(1),

    /** Answered on a world tick. */
    TICK(2);

    private final int wireValue;

    PongKind(int wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * The value this reply takes on the wire.
     *
     * @return the wire value
     */
    public int wireValue() {
        return wireValue;
    }
}
