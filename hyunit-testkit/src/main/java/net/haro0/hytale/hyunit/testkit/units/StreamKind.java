package net.haro0.hytale.hyunit.testkit.units;

/**
 * Which stream a client is opening, for {@link net.haro0.hytale.hyunit.testkit.player.BotMedia}.
 *
 * <p>Keeps the {@code Kind} suffix the protocol's {@code Type} spelling would otherwise drop: a bare
 * {@code Stream} collides with {@link java.util.stream.Stream} in any file that imports it.
 */
public enum StreamKind {

    /** The ordinary gameplay stream. */
    GAME(0),

    /** The voice stream. */
    VOICE(1);

    private final int wireValue;

    StreamKind(int wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * The value this stream takes on the wire.
     *
     * @return the wire value
     */
    public int wireValue() {
        return wireValue;
    }
}
