package net.haro0.hytale.hyunit.testkit.player;

import net.haro0.hytale.hyunit.test.HytaleServerTest;
import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Discriminates the two position readers, which no other test can.
 *
 * <p>{@code PlayerOnServer} has a published reader that must not advance time and a package-private
 * one that must. Every other test joins before it freezes, and the login's own wait leaves queued
 * manual ticks behind, so a frozen-world read there is drained by whatever those ticks left over and
 * passes whichever reader it uses.
 *
 * <p><strong>A freeze does not take hold instantly.</strong> {@code stepManual} is volatile and the
 * engine's in-flight tick still runs, so the first read issued after {@link TestWorld#freeze()} is
 * drained by that tick and tells you nothing. Measured, not assumed: a probe on a world reporting
 * {@code frozen=true pending=0} drained one read without the tick counter moving, and the very next
 * read expired. This test therefore <em>proves</em> quiescence before it asserts anything, by
 * reading until a read expires.
 *
 * <p>Lives in the mirrored package because the driving reader is deliberately not published, the
 * same arrangement {@code InboxTest} and {@code SkinTest} use.
 */
class PlayerOnServerReadsTest extends HytaleServerTest {

    @Test
    void theDrivingReaderWorksWhereNothingIsTicking(TestServer server, TestWorld world)
            throws Exception {
        try (TestPlayer bot = server.join("DrivingReader")) {
            world.resume();
            world.freeze();
            try {
                awaitQuiescence(world);

                Vector3d at = bot.onServer().positionDrivingTheWorld();
                assertNotNull(at,
                    "The driving reader advances the world until its read drains, so a world proven"
                        + " to drain nothing is exactly the case it exists for. If this throws, the"
                        + " login and relative movement have both lost the read they depend on.");
            } finally {
                world.resume();
            }
        }
    }

    @Test
    void thePublishedReaderRefusesRatherThanAdvanceTime(TestServer server, TestWorld world)
            throws Exception {
        try (TestPlayer bot = server.join("PublishedReader")) {
            world.resume();
            world.freeze();
            try {
                awaitQuiescence(world);
                long before = world.tick();

                assertThrows(AssertionError.class, () -> bot.onServer().position(),
                    "A frozen world is where the two readers have to differ. The published one is"
                        + " allowed to fail and not allowed to step, because a reader that advanced"
                        + " the clock would change the thing it was asked to report.");

                assertEquals(before, world.tick(),
                    "Failing must cost no ticks either. An expiring read that had quietly stepped"
                        + " the world on its way out would break the same promise more subtly.");
            } finally {
                world.resume();
            }
        }
    }

    /**
     * Reads until a read expires, which is the only way to know the freeze has actually taken hold:
     * a world can report frozen with nothing pending and still drain the next read from a tick that
     * was already in flight.
     */
    private static void awaitQuiescence(TestWorld world) {
        for (int attempt = 0; attempt < 5; attempt++) {
            try {
                world.read(() -> 0, Duration.ofMillis(250));
            } catch (AssertionError expired) {
                return;
            }
        }
        fail("The world kept draining reads after a freeze, so this test cannot tell the two readers"
            + " apart and would pass whichever one it used.");
    }
}
