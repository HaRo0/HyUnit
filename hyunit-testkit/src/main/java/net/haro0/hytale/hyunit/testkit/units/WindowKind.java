package net.haro0.hytale.hyunit.testkit.units;

/**
 * Which kind of window the server is being asked to open, for
 * {@link net.haro0.hytale.hyunit.testkit.player.BotUi}.
 *
 * <p>Keeps the {@code Kind} suffix: a bare {@code Window} would read as the window itself rather
 * than as which sort of window, and the value is only ever the latter.
 */
public enum WindowKind {

    /** A plain container. */
    CONTAINER(0),

    /** The crafting grid the player carries. */
    POCKET_CRAFTING(1),

    /** A basic crafting bench. */
    BASIC_CRAFTING(2),

    /** A crafting bench driven by diagrams. */
    DIAGRAM_CRAFTING(3),

    /** A crafting bench for structures. */
    STRUCTURAL_CRAFTING(4),

    /** A bench that processes its input over time. */
    PROCESSING(5),

    /** The memories window. */
    MEMORIES(6),

    /** The bench where abilities are set up. */
    ABILITY_BENCH(7);

    private final int wireValue;

    WindowKind(int wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * The value this window kind takes on the wire.
     *
     * @return the wire value
     */
    public int wireValue() {
        return wireValue;
    }
}
