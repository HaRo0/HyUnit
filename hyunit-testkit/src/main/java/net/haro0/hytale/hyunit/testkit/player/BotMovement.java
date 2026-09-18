package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.Direction;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.Position;
import com.hypixel.hytale.protocol.TeleportAck;
import com.hypixel.hytale.protocol.packets.entities.MountMovement;
import com.hypixel.hytale.protocol.packets.player.ClientMovement;
import com.hypixel.hytale.protocol.packets.player.ClientTeleport;
import com.hypixel.hytale.protocol.packets.player.RequestNoClip;
import net.haro0.hytale.hyunit.testkit.SemanticAction;
import net.haro0.hytale.hyunit.testkit.Sends;
import net.haro0.hytale.hyunit.testkit.Uncalibrated;
import net.haro0.hytale.hyunit.testkit.internal.JumpStep;
import net.haro0.hytale.hyunit.testkit.internal.MovementSimulator;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.joml.Vector3d;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Everything the player does with its own position, reached from {@link TestPlayer#movement()}.
 *
 * <p>The typed sends take a destination and an orientation and put one {@code ClientMovement} on the
 * wire per update. On top of them sit the semantic actions — {@link #moveForward}, {@link #jump} and
 * the rest — which say the same thing in world units and pace themselves like a client does. Both
 * return the player, so either kind chains.
 *
 * <p>The last position sent is remembered here, because a movement packet carries an absolute
 * position: without it an orientation-only send would move the player to the origin rather than turn
 * it in place, and a relative action would have nothing to start from.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class BotMovement {

    private final TestPlayer player;

    private volatile double posX;
    private volatile double posY;
    private volatile double posZ;
    private volatile float yaw;
    private volatile float pitch;
    private volatile boolean positionKnown;
    private final AtomicInteger unackedTeleports = new AtomicInteger();
    private volatile boolean sawTeleport;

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
        return move(x, y, z, yaw, pitch);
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
        if (!positionKnown) {
            throw new IllegalStateException("Call moveTo(...) before lookAt(...): a movement packet"
                + " carries an absolute position, so sending orientation alone would move "
                + player.username() + " to the origin.");
        }
        return move(posX, posY, posZ, yawDegrees, pitchDegrees);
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
        return sendMovement(x, y, z, yawDegrees, pitchDegrees, MovementSimulator.standing());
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
        Vector3d from = positionKnown
            ? new Vector3d(posX, posY, posZ)
            : player.onServer().positionDrivingTheWorld();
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
        return travelTo(x, y, z, steps, MovementSimulator.running());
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

    /**
     * Runs forward, in the direction the player is currently facing.
     *
     * @param blocks how far to travel, negative to back up
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer moveForward(double blocks) throws Exception {
        return travel(yaw, blocks, MovementSimulator.RUN_SPEED, MovementSimulator.running());
    }

    /**
     * Runs forward for a length of time rather than a distance.
     *
     * <p>The two spellings describe the same movement: a simulated player travels at a known speed,
     * so seconds and blocks convert exactly. Reach for this one when the test is about how long the
     * player was moving — holding an input, staying inside a trigger volume — and for
     * {@link #moveForward} when it is about where the player ended up.
     *
     * @param seconds how long to travel for, negative to back up
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer moveForwardFor(double seconds) throws Exception {
        return moveForward(seconds * MovementSimulator.RUN_SPEED);
    }

    /**
     * Runs backwards without turning round, so the player keeps facing the way it was.
     *
     * <p>Note that the packets still report the heading being faced rather than the direction of
     * travel, which is the one thing here that could not be checked against a client.
     *
     * @param blocks how far to travel
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer moveBackward(double blocks) throws Exception {
        return travel(yaw, -blocks, MovementSimulator.RUN_SPEED, MovementSimulator.running());
    }

    /**
     * Runs backwards for a length of time rather than a distance, keeping the heading being faced.
     *
     * @param seconds how long to travel for
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer moveBackwardFor(double seconds) throws Exception {
        return moveBackward(seconds * MovementSimulator.RUN_SPEED);
    }

    /**
     * Steps sideways, a quarter turn from the heading being faced.
     *
     * <p>Which side of the player positive {@code blocks} corresponds to on screen has never been
     * checked against a client; only that it is consistently the opposite of a negative value.
     *
     * @param blocks how far to travel, negative for the other side
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer strafe(double blocks) throws Exception {
        requirePosition("strafe");
        double[] offset = MovementSimulator.strafeOffset(yaw, blocks);
        return travelTo(posX + offset[0], posY, posZ + offset[1],
            MovementSimulator.stepsFor(Math.abs(blocks)), MovementSimulator.running());
    }

    /**
     * Steps sideways for a length of time rather than a distance.
     *
     * @param seconds how long to travel for, negative for the other side
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer strafeFor(double seconds) throws Exception {
        return strafe(seconds * MovementSimulator.RUN_SPEED);
    }

    /**
     * Crouches and creeps forward.
     *
     * @param blocks how far to travel
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer sneak(double blocks) throws Exception {
        return travel(yaw, blocks, MovementSimulator.SNEAK_SPEED, MovementSimulator.crouching());
    }

    /**
     * Creeps forward for a length of time rather than a distance, at the crouching speed.
     *
     * @param seconds how long to travel for
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer sneakFor(double seconds) throws Exception {
        return sneak(seconds * MovementSimulator.SNEAK_SPEED);
    }

    /**
     * Sprints forward, which is the same path as {@link #moveForward} covered faster and reported
     * in a different movement state.
     *
     * @param blocks how far to travel
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer sprint(double blocks) throws Exception {
        return travel(yaw, blocks, MovementSimulator.SPRINT_SPEED, MovementSimulator.sprinting());
    }

    /**
     * Sprints forward for a length of time rather than a distance, at the sprinting speed.
     *
     * @param seconds how long to travel for
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer sprintFor(double seconds) throws Exception {
        return sprint(seconds * MovementSimulator.SPRINT_SPEED);
    }

    /**
     * Reports standing still where the player already is, which is what a client sends when input
     * stops. The other actions already finish with one of these, so this is only needed after
     * driving the wire directly.
     *
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if the write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer stop() throws Exception {
        requirePosition("stop");
        return sendMovement(posX, posY, posZ, yaw, pitch, MovementSimulator.standing());
    }

    /**
     * Jumps on the spot, sending the whole arc as a series of updates.
     *
     * <p><strong>The arc is invented.</strong> Every other movement fact in this class was read off
     * a recording of a real client; this one was not, because no capture of a client jumping exists
     * yet. The height, the fall speed and the point at which the reported state changes from
     * jumping to falling to standing are plain projectile motion under constants chosen to look
     * reasonable. The server accepts it, which is not evidence of anything. A test that asserts the
     * shape of this arc is a regression lock on invented behaviour — it proves the simulation has
     * not changed, not that it was ever right. Only a {@code movement} capture can retire that
     * distinction.
     *
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer jump() throws Exception {
        requirePosition("jump");
        double groundY = posY;
        for (JumpStep step : MovementSimulator.jumpArc()) {
            sendMovement(posX, groundY + step.heightAboveGround(), posZ, yaw, pitch, step.states());
            Thread.sleep(Math.max(1L, Math.round(MovementSimulator.STEP_SECONDS * 1000)));
        }
        return player;
    }

    /**
     * Asks the server to turn noclip on or off. The server answers with {@code SetNoClip} rather
     * than trusting the request, so read {@link Inbox} for what it decided.
     *
     * @param enabled true to ask for noclip, false to give it up
     * @param notify whether the server should announce the change
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(RequestNoClip.class)
    @Uncalibrated(area = "movement")
    public TestPlayer requestNoClip(boolean enabled, boolean notify) throws Exception {
        RequestNoClip request = new RequestNoClip();
        request.enabled = enabled;
        request.notify = notify;
        return send(request);
    }

    /**
     * Acknowledges a teleport the server sent. The server queues an expected ack for every
     * {@code ClientTeleport} and, until the queue drains, {@code GamePacketHandler} reads a
     * movement packet's states and velocity but discards its position — so an unacked join
     * teleport leaves the bot unable to move at all. The ack echoes the id and the position the
     * server sent, which is what its tracker validates against; the server never sends a relative
     * transform, so the position can be taken as absolute.
     *
     * <p>Adopting that position as the last one sent is not bookkeeping: a teleport moves the
     * player without the bot asking, and a later relative action would otherwise start from where
     * the bot used to be.
     */
    void ackTeleport(ClientTeleport teleport) {
        Position target = teleport.modelTransform == null ? null : teleport.modelTransform.position;
        if (target == null) {
            return;
        }
        ClientMovement ack = new ClientMovement();
        ack.absolutePosition = target;
        ack.teleportAck = new TeleportAck(teleport.teleportId);
        // Counted before the flag is raised, so a reader can never see "one arrived" with nothing
        // outstanding and conclude the ack is already on the wire.
        unackedTeleports.incrementAndGet();
        sawTeleport = true;
        player.sendWithoutWaiting(ack).addListener(written -> unackedTeleports.decrementAndGet());

        posX = target.x;
        posY = target.y;
        posZ = target.z;
        positionKnown = true;
    }

    /** Whether a teleport has arrived and every ack this bot produced has reached the wire. */
    boolean joinTeleportAcked() {
        return sawTeleport && unackedTeleports.get() == 0;
    }

    /**
     * Writes one movement update and remembers where it left the player, which is what lets a later
     * orientation-only send turn in place.
     */
    private TestPlayer sendMovement(double x, double y, double z, float yawDegrees,
                                    float pitchDegrees, MovementStates states) throws Exception {
        double fromX = positionKnown ? posX : x;
        double fromY = positionKnown ? posY : y;
        double fromZ = positionKnown ? posZ : z;
        player.send(MovementSimulator.update(fromX, fromY, fromZ, x, y, z, yawDegrees, pitchDegrees,
            states));

        posX = x;
        posY = y;
        posZ = z;
        yaw = yawDegrees;
        pitch = pitchDegrees;
        positionKnown = true;
        return player;
    }

    /**
     * Spreads a move over {@code steps} updates in the given movement state, facing the direction
     * of travel and settling to standing at the destination.
     */
    private TestPlayer travelTo(double x, double y, double z, int steps, MovementStates states)
            throws Exception {
        requirePosition("walk");
        int count = Math.max(1, steps);
        double startX = posX;
        double startY = posY;
        double startZ = posZ;
        float heading = MovementSimulator.headingDegrees(x - startX, z - startZ);

        for (int i = 1; i <= count; i++) {
            double fraction = (double) i / count;
            sendMovement(startX + (x - startX) * fraction,
                startY + (y - startY) * fraction,
                startZ + (z - startZ) * fraction,
                heading, 0f, states);
            Thread.sleep(Math.max(1L, Math.round(MovementSimulator.STEP_SECONDS * 1000)));
        }
        return sendMovement(x, y, z, heading, 0f, MovementSimulator.standing());
    }

    /** Travels {@code blocks} along {@code heading} at the given pace, in that movement state. */
    private TestPlayer travel(float heading, double blocks, double blocksPerSecond,
                              MovementStates states) throws Exception {
        requirePosition("move");
        double[] offset = MovementSimulator.forwardOffset(heading, blocks);
        return travelTo(posX + offset[0], posY, posZ + offset[1],
            MovementSimulator.stepsFor(Math.abs(blocks), blocksPerSecond), states);
    }

    /**
     * Adopts the entity's position as the last one sent, so a relative action has something to work
     * from. Throws when the player has no entity yet.
     */
    private void requirePosition(String action) {
        if (positionKnown) {
            return;
        }
        Vector3d current = player.onServer().positionDrivingTheWorld();
        if (current == null) {
            throw new IllegalStateException("Cannot " + action + " before " + player.username()
                + " has a position");
        }
        posX = current.x;
        posY = current.y;
        posZ = current.z;
        positionKnown = true;
    }

    private TestPlayer send(Packet packet) throws Exception {
        player.send(packet);
        return player;
    }
}
