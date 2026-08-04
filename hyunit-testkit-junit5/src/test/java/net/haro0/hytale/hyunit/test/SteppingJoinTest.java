package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.junit.jupiter.api.Test;

import static net.haro0.hytale.hyunit.testkit.assertions.HyUnitAssertions.assertOnServer;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pins what a freeze and a tick budget do to {@code joined()}, which is not what it first looks
 * like.
 *
 * <p>Inserting a player's entity is world-thread work, so it is natural to expect that on a frozen
 * world {@code joined()} needs {@code .stepping(n)} to become true. It does not, and the reason is
 * that the state cannot be reached: {@code TestServer.join} blocks until the entity is in, and it is
 * the only way to obtain a {@link TestPlayer}. By the time any assertion can run, the answer is
 * already true and no tick will change it.
 *
 * <p>That is why the tick budget genuinely buys this terminal nothing, and why routing it through
 * the world thread was tried and reverted — the change passed and failed identically, because
 * nothing exercises the branch it added.
 */
class SteppingJoinTest extends HytaleServerTest {

    @Test
    void aFreezeDoesNotHideAJoinThatAlreadyHappened(TestServer server, TestWorld world)
            throws Exception {
        try (TestPlayer bot = server.join("Unstepped")) {
            world.freeze();
            try {
                assertOnServer(bot).joined();
            } finally {
                world.resume();
            }
        }
    }

    @Test
    void aBudgetIsAcceptedAndChangesNothing(TestServer server, TestWorld world) throws Exception {
        world.freeze();
        try (TestPlayer bot = server.join("Stepper")) {
            assertOnServer(bot).stepping(200).joined();
        } finally {
            world.resume();
        }
    }

    @Test
    void aBudgetIsRejectedOnARunningWorld(TestServer server) throws Exception {
        try (TestPlayer bot = server.join("Running")) {
            assertThrows(IllegalStateException.class,
                () -> assertOnServer(bot).stepping(5).joined(),
                "seizing manual control of a running world is what .stepping refuses to do");
        }
    }
}
