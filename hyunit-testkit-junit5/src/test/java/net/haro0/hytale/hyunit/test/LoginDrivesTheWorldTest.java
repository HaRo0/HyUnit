package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins that a login completes on a world nobody is ticking, which is the invariant the login's own
 * wait exists to hold.
 *
 * <p><strong>This does not discriminate the two position readers, and was measured not to.</strong>
 * Pointing the login's read at the non-stepping one leaves this test green, because the login's wait
 * calls {@code stepTicks(40)} in batches and whatever those ticks left queued drains the read that
 * follows. The difference between the readers is therefore a race here, not a behaviour, and a race
 * that currently falls the safe way is not something a join-level test can catch.
 * {@code PlayerOnServerReadsTest} is where the readers are actually told apart, by removing the
 * queued ticks first.
 */
class LoginDrivesTheWorldTest extends HytaleServerTest {

    @Test
    void aLoginReadsItsPositionOnAFrozenWorld(TestServer server, TestWorld world) throws Exception {
        world.freeze();
        try (TestPlayer bot = server.join("FrozenLogin")) {
            assertTrue(bot.onServer().joined(),
                "The login has to complete on a world nobody is ticking, which is the whole reason"
                    + " it is allowed to drive one.");
            assertNotNull(bot.onServer().playerRef(),
                "A completed login means the universe knows the player, not merely that join()"
                    + " returned.");
        } finally {
            world.resume();
        }
    }

    @Test
    void aRelativeMoveOnAFrozenWorldStillFindsItsStartingPoint(TestServer server, TestWorld world)
            throws Exception {
        try (TestPlayer bot = server.join("FrozenMover")) {
            world.freeze();
            try {
                bot.movement().moveForward(1);
                assertNotNull(bot.onServer().playerRef(),
                    "Movement seeds its belief from the server's position, and on a frozen world"
                        + " that seed read is only reachable by driving the world.");
            } finally {
                world.resume();
            }
        }
    }
}
