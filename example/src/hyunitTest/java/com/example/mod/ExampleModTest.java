package com.example.mod;

import net.haro0.hytale.hyunit.test.HytaleServerTest;
import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The worked example from the README, compiled and run by every build so it cannot rot.
 *
 * <p>Note there is no {@code test { }} or {@code hyunitTest { }} configuration block in this
 * module's build script — applying the {@code net.haro0.hyunit} plugin is the whole setup.
 */
class ExampleModTest extends HytaleServerTest {

    @Test
    void theWorldTicksDeterministically(TestWorld world) {
        try {
            // Stop the engine ticking this world, so the only thing advancing it is the test.
            world.freeze();
            long before = world.awaitStableTick(Duration.ofMillis(300), Duration.ofSeconds(5));

            world.step(50);

            assertEquals(before + 50, world.tick(), "the world should advance exactly 50 ticks");
        } finally {
            world.resume();
        }
    }

    @Test
    void aPlayerCanJoin(TestServer server) throws Exception {
        try (TestPlayer player = server.join("ExampleBot")) {
            assertTrue(player.onServer().joined(), "the player should be live in the world");
            assertEquals("ExampleBot", player.onServer().playerRef().getUsername());
        }
    }
}
