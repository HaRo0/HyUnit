package net.haro0.hytale.hyunit.testkit.units;

/**
 * Which rules a player plays by.
 *
 * <p>Mirrors the protocol enum of the same name so an assertion can name a game mode without the
 * caller importing one. The engine has exactly these two.
 */
public enum GameMode {

    /** The world resists: blocks take time to break and damage is real. */
    ADVENTURE(0),

    /** Build freely. */
    CREATIVE(1);

    private final int wireValue;

    GameMode(int wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * The value this game mode takes on the wire, which is also what the server stores.
     *
     * @return the wire value
     */
    public int wireValue() {
        return wireValue;
    }
}
