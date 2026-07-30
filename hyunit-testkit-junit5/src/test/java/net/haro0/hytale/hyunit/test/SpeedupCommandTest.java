package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises the {@code /hyunit speedup} command through a simulated player. The command is
 * only reachable with a real connection, because it resolves its world from
 * {@code CommandContext.senderAsPlayerRef()}.
 *
 * <p>Base ticking is stopped so the effect is measurable — on a normally-ticking world the
 * command is not observable, since {@code WorldTicker.tick} spends at most one
 * {@code getTickStepNanos()} budget per engine tick on manual steps and a world containing a
 * player already uses that whole budget for a single tick.
 *
 * <p>A frozen world cannot execute the command either, because command bodies run on the
 * world thread, so the test drives a small number of ticks to let it run.
 */
class SpeedupCommandTest extends HytaleServerTest {

    private static final int COMMAND_TICKS = 30 * 60 * 5;

    @Test
    void speedupCommandQueuesTicksOnAFrozenWorld() throws Exception {
        World world = HytaleServerHarness.defaultWorld();
        WorldTicker ticker = HytaleServerHarness.ticker(world);

        try (HytaleTestClient client = HytaleTestClient.join("SpeedBot")) {
            ticker.stopBaseTicks();
            HytaleServerHarness.awaitStableTick(world, 300, 10_000);

            client.grantPermissions("*", "hyunit", "hyunit.speedup");
            client.chat("/hyunit speedup");

            long deadline = System.nanoTime() + 30_000_000_000L;
            while (ticker.pendingSteps() < COMMAND_TICKS / 2) {
                if (System.nanoTime() > deadline) {
                    throw new AssertionError("/hyunit speedup never queued its ticks; pending="
                        + ticker.pendingSteps()
                        + "; serverMessages=" + client.serverMessages());
                }
                ticker.stepTicks(5);
                Thread.sleep(200);
            }

            assertTrue(ticker.pendingSteps() >= COMMAND_TICKS / 2,
                "command should have queued about " + COMMAND_TICKS + " manual ticks");
        } finally {
            ticker.resumeBaseTicks();
        }
    }
}
