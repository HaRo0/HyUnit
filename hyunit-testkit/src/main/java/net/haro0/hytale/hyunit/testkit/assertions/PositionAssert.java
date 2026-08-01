package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import org.joml.Vector3d;

/**
 * Assertions about where the server has a player, reached from {@link PlayerAssert#position()}.
 *
 * <p>Read from the entity store, so on a frozen world nothing drains the read and
 * {@link PlayerAssert#stepping} is what makes these answerable.
 *
 * <p>Every one takes a tolerance, and none of them defaults it. A position is a double the server
 * arrived at through physics: gravity settles a standing player a fraction below the block it is
 * on, and a movement packet the server smooths is never exactly where the bot asked to be. An
 * equality assertion on it would be a flake, so the caller states how close counts.
 */
public final class PositionAssert {

    private final PlayerCheck check;

    PositionAssert(PlayerCheck check) {
        this.check = check;
    }

    /**
     * Asserts the player is at a position, waiting for them to get there.
     *
     * <p>Each coordinate is compared on its own, so {@code tolerance} is the half-width of a box
     * around the point rather than a radius. {@link #isWithin} is the spherical one.
     *
     * @param x the expected x
     * @param y the expected y
     * @param z the expected z
     * @param tolerance how far each coordinate may differ
     * @return this
     */
    public PositionAssert is(double x, double y, double z, double tolerance) {
        requireTolerance(tolerance);
        check.expectInStore(this::observe,
            at -> at != null && Math.abs(at.x() - x) <= tolerance
                && Math.abs(at.y() - y) <= tolerance && Math.abs(at.z() - z) <= tolerance,
            "Expected the server to have the player at (" + x + ", " + y + ", " + z + "), give or"
                + " take " + tolerance + " on each axis.",
            PositionAssert::describe);
        return this;
    }

    /**
     * Asserts the player is somewhere within {@code distance} of a point, waiting for them to get
     * there.
     *
     * @param distance how far from the point still counts
     * @param x the point's x
     * @param y the point's y
     * @param z the point's z
     * @return this
     */
    public PositionAssert isWithin(double distance, double x, double y, double z) {
        if (distance <= 0) {
            throw new IllegalArgumentException("isWithin(" + distance + ", ...) is not a distance.");
        }
        check.expectInStore(this::observe,
            at -> at != null && at.distance(x, y, z) <= distance,
            "Expected the server to have the player within " + distance + " of (" + x + ", " + y
                + ", " + z + ").",
            PositionAssert::describe);
        return this;
    }

    /**
     * Asserts the player is still where {@code baseline} says, evaluated once and never waited on.
     *
     * <p>Non-change, so it is a negative: polling until it holds would succeed on the first look
     * while the player was still in flight, which is the silent false pass this layer exists to
     * avoid. The baseline is explicit because there is nowhere else to get one from — take it with
     * {@code player.onServer().position()} before whatever must not move them.
     *
     * @param baseline where the player was
     * @param tolerance how far they may have drifted and still count as not having moved
     * @return this
     */
    public PositionAssert hasNotMovedFrom(Vector3d baseline, double tolerance) {
        if (baseline == null) {
            throw new IllegalArgumentException("baseline is null");
        }
        requireTolerance(tolerance);
        check.expectInStoreOnce(".hasNotMovedFrom()", this::observe,
            at -> at != null && at.distance(baseline) <= tolerance,
            "Expected the player not to have moved more than " + tolerance + " from ("
                + baseline.x() + ", " + baseline.y() + ", " + baseline.z() + ").",
            PositionAssert::describe);
        return this;
    }

    private Vector3d observe() {
        TransformComponent transform = check.componentOf(TransformComponent.getComponentType());
        return transform == null ? null : new Vector3d(transform.getPosition());
    }

    private static void requireTolerance(double tolerance) {
        if (tolerance < 0) {
            throw new IllegalArgumentException("A tolerance of " + tolerance + " admits nothing.");
        }
    }

    private static String describe(Vector3d at) {
        return at == null
            ? "The server has no entity for them, so it has them nowhere at all."
            : "It has them at (" + at.x() + ", " + at.y() + ", " + at.z() + ").";
    }
}
