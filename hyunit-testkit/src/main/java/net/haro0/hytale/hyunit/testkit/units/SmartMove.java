package net.haro0.hytale.hyunit.testkit.units;

/**
 * Where the server should prefer to put an item when the client does not name a slot, for
 * {@link net.haro0.hytale.hyunit.testkit.player.BotInventory}.
 *
 * <p>Mirrors the protocol enum so that a test names no packet type. Each constant carries the value
 * it takes on the wire.
 */
public enum SmartMove {

    /** Equip the item, or merge it into a stack already holding the same thing. */
    EQUIP_OR_MERGE_STACK(0),

    /** Prefer the hotbar, falling back to the open window. */
    PUT_IN_HOTBAR_OR_WINDOW(1),

    /** Prefer the hotbar, falling back to the backpack. */
    PUT_IN_HOTBAR_OR_BACKPACK(2);

    private final int wireValue;

    SmartMove(int wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * The value this preference takes on the wire.
     *
     * @return the wire value
     */
    public int wireValue() {
        return wireValue;
    }
}
