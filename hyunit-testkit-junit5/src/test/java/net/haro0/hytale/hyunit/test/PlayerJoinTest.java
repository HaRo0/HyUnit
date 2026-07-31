package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerJoinTest extends HytaleServerTest {

    @Test
    void simulatedPlayerJoinsTheWorld(TestServer server) throws Exception {
        try (TestPlayer player = server.join("JoinBot")) {
            assertNotNull(player.onServer().playerRef(), "universe should know the joined player");
            assertEquals("JoinBot", player.onServer().playerRef().getUsername());
            assertTrue(player.onServer().joined(), "player entity should be live in the world");
        }
    }

    @Test
    void twoPlayersCanBeConnectedAtOnce(TestServer server) throws Exception {
        try (TestPlayer alice = server.join("Alice");
             TestPlayer bob = server.join("Bob")) {

            assertTrue(alice.onServer().joined(), "Alice should be live in the world");
            assertTrue(bob.onServer().joined(), "Bob should be live in the world");
            assertNotEquals(alice.onServer().playerRef().getUuid(), bob.onServer().playerRef().getUuid(),
                "both players should be distinct entities");
        }
    }
}
