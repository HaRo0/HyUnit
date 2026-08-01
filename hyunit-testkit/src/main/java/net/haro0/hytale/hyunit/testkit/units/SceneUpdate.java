package net.haro0.hytale.hyunit.testkit.units;

/**
 * What a machinima scene edit does, for {@link net.haro0.hytale.hyunit.testkit.player.BotMedia}.
 *
 * <p>Mirrors the protocol enum so that a test names no packet type. Each constant carries the value
 * it takes on the wire.
 */
public enum SceneUpdate {

    /** Replace the scene's contents. */
    UPDATE(0),

    /** Start playback. */
    PLAY(1),

    /** Halt playback. */
    STOP(2),

    /** Seek to a single frame. */
    FRAME(3),

    /** Persist the scene. */
    SAVE(4);

    private final int wireValue;

    SceneUpdate(int wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * The value this edit takes on the wire.
     *
     * @return the wire value
     */
    public int wireValue() {
        return wireValue;
    }
}
