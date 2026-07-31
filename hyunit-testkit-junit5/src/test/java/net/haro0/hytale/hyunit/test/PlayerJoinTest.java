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
            assertNotNull(player.playerRef(), "universe should know the joined player");
            assertEquals("JoinBot", player.playerRef().getUsername());
            assertTrue(player.isJoined(), "player entity should be live in the world");
        }
    }

    @Test
    void twoPlayersCanBeConnectedAtOnce(TestServer server) throws Exception {
        try (TestPlayer alice = server.join("Alice");
             TestPlayer bob = server.join("Bob")) {

            assertTrue(alice.isJoined(), "Alice should be live in the world");
            assertTrue(bob.isJoined(), "Bob should be live in the world");
            assertNotEquals(alice.playerRef().getUuid(), bob.playerRef().getUuid(),
                "both players should be distinct entities");
        }
    }
}
