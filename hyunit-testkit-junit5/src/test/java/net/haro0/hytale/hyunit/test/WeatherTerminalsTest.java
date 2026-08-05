package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.builtin.weather.resources.WeatherResource;
import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.junit.jupiter.api.Test;

import static net.haro0.hytale.hyunit.testkit.assertions.HyUnitAssertions.assertOnServer;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the four weather terminals, and the three ways each could have passed having checked
 * nothing.
 *
 * <p>Weather is readable without any player because an environment is a property of the
 * <strong>block</strong> — {@code BlockChunk.getEnvironment} — not of whoever is standing on it.
 * That is what makes {@link #theWeatherAtAPlaceNeedsNoPlayer()} the load-bearing test here: an
 * earlier reading of the engine concluded the opposite, that only a forced override was readable
 * world-side, and would have shipped a terminal that could only ever report a lock.
 *
 * <p>The sentinels are the trap. An unloaded chunk yields {@code Environment.UNKNOWN_ID} and a world
 * that has never ticked yields {@code NOT_FOUND}; both are integers that compare equal to each other
 * happily. Each is turned into a failure that names the missing precondition, and
 * {@link #anUnloadedChunkFailsRatherThanReadsASentinel()} is what proves it.
 */
class WeatherTerminalsTest extends HytaleServerTest {

    @Test
    void theWeatherAtAPlaceNeedsNoPlayer(TestWorld world) {
        world.loadChunkTicking(0, 0);

        String actual = weatherNameAt(world, 0, 180, 0);
        assertNotNull(actual, "Every loaded position has an environment, and every environment has a"
            + " weather rolled for it — with nobody standing there.");
        assertOnServer(world).weatherAt(0, 180, 0, actual);
    }

    @Test
    void anUnloadedChunkFailsRatherThanReadsASentinel(TestWorld world) {
        // Far from anything the suite loads. An unloaded column has no environment, and the engine
        // says so with UNKNOWN_ID rather than an error — which would compare equal to another
        // sentinel and pass.
        AssertionError thrown = assertThrows(AssertionError.class,
            () -> assertOnServer(world).weatherAt(8_000_000, 180, 8_000_000, "Zone1_Rain"));

        // WorldSettle wraps a failing observation, so the precondition is in the cause.
        String reported = thrown.getMessage()
            + (thrown.getCause() == null ? "" : " | " + thrown.getCause().getMessage());
        assertTrue(reported.contains("chunk") || reported.contains("environment"),
            "The failure has to name the missing precondition, or it reads as 'the weather is wrong'"
                + " when the truth is 'nobody asked the right question'. Got: " + reported);
    }

    @Test
    void anUnknownEnvironmentIsRejectedRatherThanRegistered(TestWorld world) {
        assertThrows(IllegalArgumentException.class,
            () -> assertOnServer(world).weatherIn("Definitely_Not_An_Environment", "Zone1_Rain"),
            "A misspelt name must not become a lookup that registers a placeholder in the shared"
                + " asset registry — the same trap getBlockIdOrUnknown sets.");
    }

    @Test
    void forcingTheWeatherBeatsWhateverTheSkyRolled(TestWorld world) {
        world.loadChunkTicking(0, 0);
        String rolled = weatherNameAt(world, 0, 180, 0);
        assertNotNull(rolled, "The environment weather has to be readable before forcing, because"
            + " forcing stops it being updated at all.");

        assertOnServer(world).weatherIsNotForced();
        try {
            world.call(() -> {
                weather(world).setForcedWeather("Zone1_Rain");
                return null;
            });

            assertOnServer(world).weatherIsForcedTo("Zone1_Rain");
        } finally {
            world.call(() -> {
                weather(world).setForcedWeather(null);
                return null;
            });
        }
        assertOnServer(world).weatherIsNotForced();
    }

    @Test
    void aBotIsToldTheWeather(TestServer server, TestWorld world) throws Exception {
        world.loadChunkTicking(0, 0);
        try (TestPlayer bot = server.join("WeatherWatcher")) {
            world.call(() -> {
                weather(world).setForcedWeather("Zone1_Rain");
                return null;
            });
            try {
                // The server pushes weather to a client about once a second, so this waits.
                assertOnServer(bot).weatherIs("Zone1_Rain");
            } finally {
                world.call(() -> {
                    weather(world).setForcedWeather(null);
                    return null;
                });
            }
        }
    }

    private static String weatherNameAt(TestWorld world, int x, int y, int z) {
        // Reads the same two engine calls the terminal does, so the test knows what to assert
        // without hard-coding a weather the world is entitled to change on the hour.
        return world.call(() -> {
            var chunkStore = world.raw().getChunkStore();
            var chunkRef = chunkStore.getChunkReference(
                com.hypixel.hytale.math.util.ChunkUtil.indexChunkFromBlock(x, z));
            var chunk = chunkStore.getStore().getComponent(chunkRef,
                com.hypixel.hytale.server.core.universe.world.chunk.BlockChunk.getComponentType());
            int environment = chunk.getEnvironment(new org.joml.Vector3i(x, y, z));
            int index = weather(world).getWeatherIndexForEnvironment(environment);
            var asset = com.hypixel.hytale.server.core.asset.type.weather.config.Weather
                .getAssetMap().getAsset(index);
            return asset == null ? null : asset.getId();
        });
    }

    private static WeatherResource weather(TestWorld world) {
        return world.raw().getEntityStore().getStore()
            .getResource(WeatherResource.getResourceType());
    }
}
