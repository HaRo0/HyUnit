package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerJoinTest extends HytaleServerTest {

    @Test
    void simulatedPlayerJoinsTheWorld() throws Exception {
        try (HytaleTestClient client = HytaleTestClient.join("JoinBot")) {
            PlayerRef ref = client.playerRef();
            assertNotNull(ref, "universe should know the joined player");
            assertEquals("JoinBot", ref.getUsername());
            assertTrue(client.isJoined(), "player entity should be live in the world");
        }
    }

    @Test
    void twoPlayersCanBeConnectedAtOnce() throws Exception {
        try (HytaleTestClient alice = HytaleTestClient.join("Alice");
             HytaleTestClient bob = HytaleTestClient.join("Bob")) {

            assertTrue(alice.isJoined(), "Alice should be live in the world");
            assertTrue(bob.isJoined(), "Bob should be live in the world");
            assertEquals(2, java.util.stream.Stream.of(alice, bob)
                .map(HytaleTestClient::playerRef)
                .filter(java.util.Objects::nonNull)
                .map(PlayerRef::getUuid)
                .distinct()
                .count(), "both players should be distinct entities");
        }
    }
}
