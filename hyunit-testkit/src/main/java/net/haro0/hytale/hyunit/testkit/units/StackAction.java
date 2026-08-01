package net.haro0.hytale.hyunit.testkit.units;

/**
 * A bulk operation on the stacks in an inventory section, for
 * {@link net.haro0.hytale.hyunit.testkit.player.BotInventory}.
 *
 * <p>Named for what the four values do rather than after the packet: {@code InventoryAction} is
 * itself a protocol type a consumer can import in the same file, so mirroring that spelling would
 * force one of the two to be written out in full at the call site.
 */
public enum StackAction {

    /** Move everything out of the section. */
    TAKE_ALL(0),

    /** Move everything into the section. */
    PUT_ALL(1),

    /** Merge loose items into stacks that already hold the same thing. */
    QUICK_STACK(2),

    /** Reorder the section. */
    SORT(3);

    private final int wireValue;

    StackAction(int wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * The value this action takes on the wire.
     *
     * @return the wire value
     */
    public int wireValue() {
        return wireValue;
    }
}
