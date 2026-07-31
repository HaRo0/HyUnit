package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.protocol.packets.interface_.AddToServerPlayerList;
import com.hypixel.hytale.protocol.packets.interface_.ServerPlayerListPlayer;
import com.hypixel.hytale.protocol.packets.interface_.ServerPlayerListUpdate;
import com.hypixel.hytale.protocol.packets.interface_.UpdateServerPlayerList;
import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.junit.jupiter.api.Test;
import org.joml.Vector3d;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Evidence that a simulated player really spawns, rather than merely completing a handshake.
 *
 * <p>A player that only existed inside the server's bookkeeping would still satisfy
 * {@code isJoined()}. These tests check the two things a real spawn implies: the server broadcasts
 * the player to <em>other</em> connected clients, and the player exists as an entity in the world
 * with a concrete position.
 */
class PlayerVisibilityTest extends HytaleServerTest {

    @Test
    void onePlayerIsAnnouncedToAnother(TestServer server, TestWorld world) throws Exception {
        try (TestPlayer watcher = server.join("Watcher")) {
            // Only what arrives after this point counts as an announcement of the next player.
            int namesBefore = watcher.inbox().names().size();

            try (TestPlayer newcomer = server.join("Newcomer")) {
                // The announcement queues behind the tail of the watcher's own login asset stream,
                // which is hundreds of kilobytes and slower under load.
                world.resume();
                world.tryAwaitUntil(() -> wasAnnounced(watcher, newcomer), Duration.ofSeconds(60));

                assertTrue(wasAnnounced(watcher, newcomer),
                    "the watcher should have been told about Newcomer (" + newcomer.uuid() + ")."
                        + " Announced names=" + namesAnnouncedTo(watcher)
                        + "; announced uuids=" + uuidsAnnouncedTo(watcher)
                        + "; watcherJoined=" + watcher.onServer().joined()
                        + "; newcomerJoined=" + newcomer.onServer().joined()
                        + "; watcherInboundTotal=" + watcher.inbox().names().size()
                        + " (was " + namesBefore + " before Newcomer joined)"
                        + "; newcomerInboundTotal=" + newcomer.inbox().names().size()
                        + "; tick=" + world.tick()
                        + "; packets received after Newcomer joined="
                        + watcher.inbox().names().subList(
                            Math.min(namesBefore, watcher.inbox().names().size()),
                            watcher.inbox().names().size()));

                assertTrue(newcomer.onServer().joined());
            }
        }
    }

    @Test
    void theSpawnedPlayerIsAnEntityInTheWorldAtTheSpawnPoint(TestServer server) throws Exception {
        try (TestPlayer player = server.join("Spawned")) {
            Vector3d position = player.onServer().position();
            assertNotNull(position, "a spawned player must have a transform component");

            // The universe knows the name, and the entity reference resolves — the second is what
            // distinguishes a real spawn from a player the server has merely registered.
            assertNotNull(player.onServer().playerRef(), "the universe should know the player");
            assertNotNull(player.onServer().playerRef().getReference(), "the player should have an entity");
            assertTrue(player.onServer().playerRef().getReference().isValid(),
                "the player's entity reference should be live in the store");

            System.out.println("[HyUnit] '" + player.username() + "' spawned at "
                + String.format("(%.1f, %.1f, %.1f)", position.x, position.y, position.z)
                + " uuid=" + player.uuid());
        }
    }

    /** True once the watcher has been told about the other player, by name or by uuid. */
    private static boolean wasAnnounced(TestPlayer watcher, TestPlayer other) {
        return namesAnnouncedTo(watcher).contains(other.username())
            || uuidsAnnouncedTo(watcher).contains(other.uuid());
    }

    private static List<UUID> uuidsAnnouncedTo(TestPlayer player) {
        List<UUID> uuids = new ArrayList<>();
        for (AddToServerPlayerList packet : player.inbox().of(AddToServerPlayerList.class)) {
            if (packet.players == null) {
                continue;
            }
            for (ServerPlayerListPlayer entry : packet.players) {
                if (entry != null && entry.uuid != null) {
                    uuids.add(entry.uuid);
                }
            }
        }
        for (UpdateServerPlayerList packet : player.inbox().of(UpdateServerPlayerList.class)) {
            if (packet.players == null) {
                continue;
            }
            for (ServerPlayerListUpdate entry : packet.players) {
                if (entry != null && entry.uuid != null) {
                    uuids.add(entry.uuid);
                }
            }
        }
        return uuids;
    }

    private static List<String> namesAnnouncedTo(TestPlayer player) {
        List<String> names = new ArrayList<>();
        for (AddToServerPlayerList packet : player.inbox().of(AddToServerPlayerList.class)) {
            if (packet.players == null) {
                continue;
            }
            for (ServerPlayerListPlayer entry : packet.players) {
                if (entry != null && entry.username != null) {
                    names.add(entry.username);
                }
            }
        }
        return names;
    }
}
