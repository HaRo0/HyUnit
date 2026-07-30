package net.haro0.hytale.hyunit.testkit.internal;

import com.hypixel.hytale.protocol.Direction;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.protocol.Position;
import com.hypixel.hytale.protocol.Vector3d;
import com.hypixel.hytale.protocol.packets.player.ClientMovement;

import java.util.ArrayList;
import java.util.List;

/**
 * Turns intended motion into the movement packets a real client sends.
 *
 * <p>Every fact encoded here was measured against a running client or read out of the engine, and
 * is recorded in {@code CLAUDE.md}. Nothing outside this class writes a simulated player's
 * position, so there is one place to correct when a capture contradicts it.
 *
 * <p>Internal: not published API, and not subject to the compatibility promise.
 */
public final class MovementSimulator {

    /**
     * Wall-clock spacing between movement updates, also used to derive a velocity from each step.
     * A real client sends roughly every 16.7ms — once a frame at 60fps, not once a tick — and that
     * rate is what makes movement look continuous rather than stepped.
     */
    public static final double STEP_SECONDS = 1.0 / 60.0;

    /** Blocks per second a real client covers at a normal run. */
    public static final double RUN_SPEED = 5.5;

    /**
     * Upward speed a simulated jump leaves the ground with, in blocks per second.
     *
     * <p><strong>Invented, not measured.</strong> Unlike {@link #RUN_SPEED} and
     * {@link #STEP_SECONDS}, no recording of a real client jumping exists. This and
     * {@link #GRAVITY} were picked together to give an apex of exactly one block — a round number
     * chosen so the value reads as a placeholder rather than as something that was observed.
     */
    public static final double JUMP_SPEED = 8.0;

    /** Downward acceleration applied over a jump, in blocks per second squared. Invented; see
     * {@link #JUMP_SPEED}. */
    public static final double GRAVITY = 32.0;

    /** Blocks per second while crouched. Invented; no capture backs it. */
    public static final double SNEAK_SPEED = 1.5;

    /** Blocks per second while sprinting. Invented; no capture backs it. */
    public static final double SPRINT_SPEED = 8.0;

    private MovementSimulator() {
    }

    /** The engine derives yaw from a direction as {@code atan2(-x, -z)}; this API takes degrees. */
    public static float headingDegrees(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, -dz));
    }

    /** How many updates a distance takes at running pace, at least one. */
    public static int stepsFor(double distance) {
        return stepsFor(distance, RUN_SPEED);
    }

    /**
     * How many updates a distance takes at a given pace, at least one.
     *
     * @param distance blocks to cover
     * @param blocksPerSecond the pace to cover them at
     * @return the number of updates
     */
    public static int stepsFor(double distance, double blocksPerSecond) {
        return Math.max(1, (int) Math.ceil(distance / (blocksPerSecond * STEP_SECONDS)));
    }

    /** The state a client reports standing still, and in its first packet after joining. */
    public static MovementStates standing() {
        MovementStates states = new MovementStates();
        states.idle = true;
        states.horizontalIdle = true;
        states.onGround = true;
        return states;
    }

    /**
     * The state a real client reports while moving normally. It sets {@code running}, not
     * {@code walking} — {@code walking} shows up only in passing, so using it gives a gait the
     * client does not normally render.
     */
    public static MovementStates running() {
        MovementStates states = new MovementStates();
        states.running = true;
        states.onGround = true;
        return states;
    }

    /**
     * The state a client reports while crouched. Only {@code crouching} and {@code onGround} are
     * set: whether a real client also reports a gait flag while crouched has never been observed,
     * and guessing one would be inventing detail rather than leaving it absent.
     */
    public static MovementStates crouching() {
        MovementStates states = new MovementStates();
        states.crouching = true;
        states.onGround = true;
        return states;
    }

    /** The state a client is assumed to report while sprinting. Unverified. */
    public static MovementStates sprinting() {
        MovementStates states = new MovementStates();
        states.sprinting = true;
        states.onGround = true;
        return states;
    }

    /** Rising off the ground. Unverified. */
    public static MovementStates jumping() {
        MovementStates states = new MovementStates();
        states.jumping = true;
        return states;
    }

    /** Descending with no ground contact. Unverified. */
    public static MovementStates falling() {
        MovementStates states = new MovementStates();
        states.falling = true;
        return states;
    }

    /**
     * One update of a simulated jump.
     *
     * @param heightAboveGround blocks above the point the jump started from
     * @param states the movement states to report at this point in the arc
     */
    public record JumpStep(double heightAboveGround, MovementStates states) {
    }

    /**
     * The vertical path of a jump, one entry per {@link #STEP_SECONDS} update, ending back on the
     * ground.
     *
     * <p><strong>Entirely invented.</strong> The arc is plain projectile motion under
     * {@link #JUMP_SPEED} and {@link #GRAVITY}, neither of which has ever been compared against a
     * recording of a real client. A test asserting this shape locks in what this method does today;
     * it says nothing about what Hytale does.
     *
     * @return the steps of the arc, the last of which is back at ground level and standing
     */
    public static List<JumpStep> jumpArc() {
        List<JumpStep> steps = new ArrayList<>();
        for (int i = 1; ; i++) {
            double elapsed = i * STEP_SECONDS;
            double height = JUMP_SPEED * elapsed - 0.5 * GRAVITY * elapsed * elapsed;
            if (height <= 0) {
                break;
            }
            boolean rising = JUMP_SPEED - GRAVITY * elapsed > 0;
            steps.add(new JumpStep(height, rising ? jumping() : falling()));
        }
        steps.add(new JumpStep(0.0, standing()));
        return List.copyOf(steps);
    }

    /**
     * The horizontal offset of travelling {@code blocks} along a heading, which is the inverse of
     * {@link #headingDegrees}.
     *
     * @param yawDegrees the heading to travel along
     * @param blocks how far, negative to travel backwards
     * @return the x and z offsets, in that order
     */
    public static double[] forwardOffset(float yawDegrees, double blocks) {
        double radians = Math.toRadians(yawDegrees);
        return new double[] {-Math.sin(radians) * blocks, -Math.cos(radians) * blocks};
    }

    /**
     * The horizontal offset of stepping sideways, along the heading a quarter turn from
     * {@code yawDegrees}. Which side of the player that is on screen is unverified.
     *
     * @param yawDegrees the heading being faced
     * @param blocks how far, negative to step the other way
     * @return the x and z offsets, in that order
     */
    public static double[] strafeOffset(float yawDegrees, double blocks) {
        return forwardOffset(yawDegrees + 90f, blocks);
    }

    /**
     * Builds one update carrying an absolute destination, with the velocity implied by the step
     * away from {@code fromX/fromY/fromZ}.
     *
     * @param fromX previous x, used only to derive velocity
     * @param fromY previous y
     * @param fromZ previous z
     * @param x destination x
     * @param y destination y
     * @param z destination z
     * @param yawDegrees horizontal rotation in degrees
     * @param pitchDegrees vertical rotation in degrees
     * @param states the movement states to report
     * @return the packet to send
     */
    public static ClientMovement update(double fromX, double fromY, double fromZ,
                                        double x, double y, double z,
                                        float yawDegrees, float pitchDegrees,
                                        MovementStates states) {
        // A real client sends an absolute position every update and never populates the relative
        // or wish fields; the server ignores relativePosition when an absolute one is present.
        ClientMovement movement = new ClientMovement();
        movement.absolutePosition = new Position(x, y, z);
        movement.relativePosition = null;
        // Direction is radians on the wire.
        float yawRadians = (float) Math.toRadians(yawDegrees);
        float pitchRadians = (float) Math.toRadians(pitchDegrees);
        movement.bodyOrientation = new Direction(yawRadians, pitchRadians, 0f);
        movement.lookOrientation = new Direction(yawRadians, pitchRadians, 0f);
        movement.wishMovement = null;
        movement.velocity = new Vector3d((x - fromX) / STEP_SECONDS,
            (y - fromY) / STEP_SECONDS, (z - fromZ) / STEP_SECONDS);
        movement.movementStates = states;
        return movement;
    }
}
