package net.haro0.hytale.hyunit.testkit.units;

/**
 * Who can see a server, for {@link net.haro0.hytale.hyunit.testkit.player.BotSession}.
 *
 * <p>The protocol calls this {@code Access}, which collides with a type a consumer can import in the
 * same file. The four values say who the server is visible to, which is what visibility means and
 * what access only implies.
 */
public enum Visibility {

    /** Nobody but the owner. */
    PRIVATE(0),

    /** The local network. */
    LAN(1),

    /** The owner's friends. */
    FRIEND(2),

    /** Anyone. */
    OPEN(3);

    private final int wireValue;

    Visibility(int wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * The value this visibility takes on the wire.
     *
     * @return the wire value
     */
    public int wireValue() {
        return wireValue;
    }
}
