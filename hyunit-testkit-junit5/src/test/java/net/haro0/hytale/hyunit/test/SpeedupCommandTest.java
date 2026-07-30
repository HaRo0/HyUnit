package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestPlayer;
import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.TestWorld;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises the {@code /hyunit speedup} command through a simulated player. The command is only
 * reachable with a real connection, because it resolves its world from
 * {@code CommandContext.senderAsPlayerRef()}.
 *
 * <p>The world is frozen so the effect is measurable — on a normally-ticking world the command
 * is not observable, since the ticker spends at most one tick period per engine tick on manual
 * steps and a world containing a player already uses that whole budget for a single tick.
 *
 * <p>A frozen world cannot execute the command either, because command bodies run on the world
 * thread, so a few ticks are driven to let it run.
 */
class SpeedupCommandTest extends HytaleServerTest {

    private static final int COMMAND_TICKS = 30 * 60 * 5;

    @Test
    void speedupCommandQueuesTicksOnAFrozenWorld(TestServer server, TestWorld world) throws Exception {
        try (TestPlayer player = server.join("SpeedBot")) {
            world.freeze();
            world.awaitStableTick(Duration.ofMillis(300), Duration.ofSeconds(10));

            player.grantPermissions("*", "hyunit", "hyunit.speedup");
            player.chat("/hyunit speedup");

            long deadline = System.nanoTime() + 30_000_000_000L;
            while (world.ticker().pendingSteps() < COMMAND_TICKS / 2) {
                if (System.nanoTime() > deadline) {
                    throw new AssertionError("/hyunit speedup never queued its ticks; pending="
                        + world.ticker().pendingSteps()
                        + "; serverMessages=" + player.serverMessages());
                }
                world.ticker().stepTicks(5);
                Thread.sleep(200);
            }

            assertTrue(world.ticker().pendingSteps() >= COMMAND_TICKS / 2,
                "command should have queued about " + COMMAND_TICKS + " manual ticks");
        } finally {
            world.resume();
        }
    }
}
