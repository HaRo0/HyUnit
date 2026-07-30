package net.haro0.hytale.hyunit.testkit;

import com.hypixel.hytale.protocol.Direction;
import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.Position;
import com.hypixel.hytale.protocol.packets.entities.MountMovement;
import com.hypixel.hytale.protocol.packets.player.ClientMovement;
import net.haro0.hytale.hyunit.testkit.internal.MovementSimulator;
import org.joml.Vector3d;

/**
 * The typed movement sends, reached from {@link TestPlayer#movement()}.
 *
 * <p>These take a destination and an orientation and put one {@code ClientMovement} on the wire per
 * update. The semantic actions on {@link TestPlayer} — {@code moveForward}, {@code jump} and the
 * rest — express the same traffic as intent and stay there so they still chain.
 *
 * <p>The last position sent is remembered on the player, not here: a movement packet carries an
 * absolute position, so orientation-only sends need something to turn in place around.
 */
public final class MovementSends {

    private final TestPlayer player;

    MovementSends(TestPlayer player) {
        this.player = player;
    }

    /**
     * Moves to an absolute position, keeping the current orientation.
     *
     * <p>The server validates movement, so a position it considers impossible may be corrected or
     * ignored. Assert on the entity's actual position rather than assuming the move took effect.
     *
     * @param x world x
     * @param y world y
     * @param z world z
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer moveTo(double x, double y, double z) throws Exception {
        return move(x, y, z, player.yaw, player.pitch);
    }

    /**
     * Turns to face a direction, keeping the last position sent.
     *
     * @param yawDegrees horizontal rotation
     * @param pitchDegrees vertical rotation
     * @return this player
     * @throws IllegalStateException if no position has been sent yet, since orientation alone
     *     would move the player to the origin
     * @throws Exception if the write fails
     */
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer lookAt(float yawDegrees, float pitchDegrees) throws Exception {
        if (!player.positionKnown) {
            throw new IllegalStateException("Call moveTo(...) before lookAt(...): a movement packet"
                + " carries an absolute position, so sending orientation alone would move "
                + player.username() + " to the origin.");
        }
        return move(player.posX, player.posY, player.posZ, yawDegrees, pitchDegrees);
    }

    /**
     * Sends a movement packet with both position and orientation.
     *
     * @param x world x
     * @param y world y
     * @param z world z
     * @param yawDegrees horizontal rotation
     * @param pitchDegrees vertical rotation
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer move(double x, double y, double z, float yawDegrees, float pitchDegrees)
            throws Exception {
        return player.sendMovement(x, y, z, yawDegrees, pitchDegrees,
            MovementSimulator.standing());
    }

    /**
     * Walks towards a position in small steps, reporting walking movement states and facing the
     * direction of travel.
     *
     * <p>Unlike {@link #moveTo}, which sends one packet with idle states, this sends a series of
     * packets so other clients see continuous motion rather than a jump. Updates are spaced like a
     * real client's, and the number of them is chosen so the player covers the distance at a normal
     * running speed — so the call takes about {@code distance / 5.5} seconds of real time.
     *
     * @param x target x
     * @param y target y
     * @param z target z
     * @return this player
     * @throws Exception if a write fails
     */
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer walkTo(double x, double y, double z) throws Exception {
        Vector3d from = player.positionKnown
            ? new Vector3d(player.posX, player.posY, player.posZ) : player.position();
        double distance = from == null ? 0.0 : from.distance(x, y, z);
        return walkTo(x, y, z, MovementSimulator.stepsFor(distance));
    }

    /**
     * Walks to a position over an explicit number of updates. Prefer
     * {@link #walkTo(double, double, double)}, which paces itself at the speed a real client runs.
     *
     * @param x target x
     * @param y target y
     * @param z target z
     * @param steps how many packets to spread the movement over, at least 1
     * @return this player
     * @throws Exception if a write fails
     */
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer walkTo(double x, double y, double z, int steps) throws Exception {
        return player.travelTo(x, y, z, steps, MovementSimulator.running());
    }

    /**
     * Moves whatever the player is riding, which the client drives rather than the server.
     *
     * @param x world x
     * @param y world y
     * @param z world z
     * @param yawDegrees the mount's heading
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(MountMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer mountMoveTo(double x, double y, double z, float yawDegrees) throws Exception {
        MountMovement movement = new MountMovement();
        movement.absolutePosition = new Position(x, y, z);
        movement.bodyOrientation = new Direction((float) Math.toRadians(yawDegrees), 0f, 0f);
        movement.movementStates = MovementSimulator.running();
        return send(movement);
    }

    private TestPlayer send(Packet packet) throws Exception {
        player.send(packet);
        return player;
    }
}
