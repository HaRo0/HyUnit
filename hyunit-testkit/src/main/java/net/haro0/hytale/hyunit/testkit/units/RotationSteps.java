package net.haro0.hytale.hyunit.testkit.units;

import java.util.Objects;

/**
 * How a placed block is turned, as three quarter-turn steps.
 *
 * <p>Stands for the engine's rotation tuple without naming it. The three axes are kept as one value
 * rather than three adjacent parameters on
 * {@link net.haro0.hytale.hyunit.testkit.assertions.BlockAssert}, because three same-typed arguments
 * in a row is a positional mistake waiting to happen and the failure message needs something to
 * print either way.
 *
 * @param yaw the turn about the vertical axis
 * @param pitch the turn about the lateral axis
 * @param roll the turn about the forward axis
 */
public record RotationSteps(QuarterTurn yaw, QuarterTurn pitch, QuarterTurn roll) {

    /** A block placed unrotated, which is almost every block. */
    public static final RotationSteps NONE =
        new RotationSteps(QuarterTurn.NONE, QuarterTurn.NONE, QuarterTurn.NONE);

    /**
     * Checks that every axis is present.
     *
     * @throws NullPointerException if any axis is null
     */
    public RotationSteps {
        Objects.requireNonNull(yaw, "yaw");
        Objects.requireNonNull(pitch, "pitch");
        Objects.requireNonNull(roll, "roll");
    }

    /**
     * A rotation about all three axes.
     *
     * @param yaw the turn about the vertical axis
     * @param pitch the turn about the lateral axis
     * @param roll the turn about the forward axis
     * @return the rotation
     */
    public static RotationSteps of(QuarterTurn yaw, QuarterTurn pitch, QuarterTurn roll) {
        return new RotationSteps(yaw, pitch, roll);
    }

    /**
     * A rotation about the vertical axis alone, which is how most blocks are turned.
     *
     * @param yaw the turn about the vertical axis
     * @return the rotation
     */
    public static RotationSteps yaw(QuarterTurn yaw) {
        return new RotationSteps(yaw, QuarterTurn.NONE, QuarterTurn.NONE);
    }

    @Override
    public String toString() {
        return "yaw=" + yaw.degrees() + " pitch=" + pitch.degrees() + " roll=" + roll.degrees();
    }
}
