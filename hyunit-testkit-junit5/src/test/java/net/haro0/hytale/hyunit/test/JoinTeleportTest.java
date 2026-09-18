package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the outcome of the teleport handshake a joining bot has to complete.
 *
 * <p>{@code ClientReady} can queue a world-join teleport, and until the ack queue drains the server
 * reads a movement packet's states and velocity but throws its position away. A bot that never acks
 * therefore cannot move at all while every send it makes still succeeds — the failure is silence,
 * not an error, which is why it earns a test rather than being left to the movement assertions that
 * first exposed it.
 *
 * <p>What is asserted here is the <em>effect</em>, not the packet. The teleport is not guaranteed:
 * it is queued only while {@code isWaitingForClientReady()} holds, and a join has been observed
 * reaching the world without one — so {@code TestPlayer} waits for the ack on a grace period rather
 * than demanding one, and a test that asserted the packet's arrival would be locking in behaviour
 * that varies.
 */
class JoinTeleportTest extends HytaleServerTest {

    @Test
    void theFirstMoveAfterJoiningIsNotDiscarded(TestServer server, TestWorld world) throws Exception {
        try (TestPlayer player = server.join("Mover")) {
            Vector3d start = player.onServer().position();
            assertNotNull(start);

            // No settling step first: the point is that the very first move a caller makes lands,
            // which is exactly what an unacked teleport silently prevents.
            player.movement().moveTo(start.x + 2.0, start.y, start.z + 2.0);
            world.step(20);

            Vector3d moved = player.onServer().position();
            assertNotNull(moved);
            assertTrue(moved.distance(start) > 0.5,
                "the first move after joining should reach the server; start=" + start
                    + " now=" + moved + " received=" + player.inbox().names());
        }
    }
}
