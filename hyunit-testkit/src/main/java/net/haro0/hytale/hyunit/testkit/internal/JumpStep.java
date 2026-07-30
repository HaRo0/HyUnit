package net.haro0.hytale.hyunit.testkit.internal;

import com.hypixel.hytale.protocol.MovementStates;

/**
 * One update of a simulated jump.
 *
 * <p>Internal: not published API, and not subject to the compatibility promise.
 *
 * @param heightAboveGround blocks above the point the jump started from
 * @param states the movement states to report at this point in the arc
 */
public record JumpStep(double heightAboveGround, MovementStates states) {
}
