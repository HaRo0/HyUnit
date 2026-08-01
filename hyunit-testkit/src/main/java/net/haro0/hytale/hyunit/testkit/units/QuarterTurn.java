package net.haro0.hytale.hyunit.testkit.units;

/**
 * One of the four rotations a block can be placed at, read by
 * {@link net.haro0.hytale.hyunit.testkit.assertions.BlockAssert}.
 *
 * <p>The type name states the only four values it can hold, which is why it is not called
 * {@code Rotation} — that spelling collides twice in the engine — nor {@code Facing}, which names a
 * direction the engine derives from a rotation rather than the rotation itself.
 *
 * <p>Unlike the other mirrors this carries <b>no wire value</b>. It is read-side only: it reaches a
 * test through a block assertion, and no method here ever puts it on the wire. A wire value is
 * reachable — the engine enum does serialise — but publishing one would name a number nothing in
 * this codebase uses. What it exposes instead is {@link #degrees()}, which is in the engine source
 * and therefore not an inference.
 */
public enum QuarterTurn {

    /** Unrotated. */
    NONE(0),

    /** A quarter turn. */
    NINETY(90),

    /** A half turn. */
    ONE_EIGHTY(180),

    /** Three quarter turns. */
    TWO_SEVENTY(270);

    private final int degrees;

    QuarterTurn(int degrees) {
        this.degrees = degrees;
    }

    /**
     * How far this turns, in degrees.
     *
     * @return 0, 90, 180 or 270
     */
    public int degrees() {
        return degrees;
    }
}
