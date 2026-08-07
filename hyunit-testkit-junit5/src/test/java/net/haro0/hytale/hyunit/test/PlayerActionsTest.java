package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.player.ToClient;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.junit.jupiter.api.Test;
import org.joml.Vector3d;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Covers the client-input surface: position, movement, and keepalive. */
class PlayerActionsTest extends HytaleServerTest {

    @Test
    void aJoinedPlayerHasAPosition(TestServer server) throws Exception {
        try (TestPlayer player = server.join("Stander")) {
            Vector3d position = player.onServer().position();
            assertNotNull(position, "a joined player should have a transform");
            assertTrue(Double.isFinite(position.x) && Double.isFinite(position.y)
                && Double.isFinite(position.z), "position should be finite: " + position);
        }
    }

    @Test
    void movementMovesThePlayer(TestServer server, TestWorld world) throws Exception {
        try (TestPlayer player = server.join("Walker")) {
            Vector3d start = player.onServer().position();
            assertNotNull(start);

            player.movement().moveTo(start.x + 2.0, start.y, start.z + 2.0);
            world.step(20);

            Vector3d moved = player.onServer().position();
            assertNotNull(moved);
            assertTrue(moved.distance(start) > 0.5,
                "expected the player to move; start=" + start + " now=" + moved);
        }
    }

    @Test
    void walkingCoversTheDistanceInSteps(TestServer server) throws Exception {
        try (TestPlayer player = server.join("Strider")) {
            Vector3d start = player.onServer().position();
            assertNotNull(start);

            player.movement().walkTo(start.x + 3.0, start.y, start.z, 6);

            Vector3d end = player.onServer().position();
            assertNotNull(end);
            assertTrue(end.distance(start) > 2.0,
                "walking should cover most of the distance; start=" + start + " end=" + end);
        }
    }

    @Test
    void turningInPlaceDoesNotRequireAPositionArgument(TestServer server, TestWorld world) throws Exception {
        try (TestPlayer player = server.join("Turner")) {
            Vector3d start = player.onServer().position();
            player.movement().moveTo(start.x, start.y, start.z);

            player.movement().lookAt(90f, 0f);
            world.step(10);

            Vector3d after = player.onServer().position();
            assertTrue(after.distance(start) < 1.0,
                "looking around should not move the player; start=" + start + " now=" + after);
        }
    }

    @Test
    void blockInteractionIsAcceptedByTheServer(TestServer server, TestWorld world) throws Exception {
        try (TestPlayer player = server.join("Miner")) {
            Vector3d at = player.onServer().position();
            int x = (int) Math.floor(at.x);
            int y = (int) Math.floor(at.y) + 1;
            int z = (int) Math.floor(at.z);

            world.loadChunkTicking(x, z);
            world.setBlock(x, y, z, "Bench_Furnace");
            world.step(5);

            player.movement().moveTo(at.x, at.y, at.z);
            player.inventory().activeSlot(0);
            player.interaction().breakBlock(x, y, z);
            player.interaction().useBlock(x, y, z);
            world.step(40);

            assertTrue(player.onServer().joined(),
                "interaction packets should not disconnect the player; inbound="
                    + player.inbox().names());
        }
    }

    @Test
    void theServerKeepaliveIsReceivedAndTheConnectionSurvives(TestServer server, TestWorld world)
            throws Exception {
        try (TestPlayer player = server.join("Idler")) {
            try {
                world.awaitUntil(() -> player.inbox().has(ToClient.PING),
                    "at least one keepalive Ping from the server", Duration.ofSeconds(60));
                // Catching AssertionError is safe here: the condition path never submits to the world
                // thread, so the only AssertionError this can see is the wait's own expiry.
            } catch (AssertionError e) {
                throw new AssertionError(e.getMessage() + " received=" + player.inbox().names(), e);
            }

            assertTrue(player.onServer().joined(), "the player should still be connected after answering pings");
        }
    }
}
