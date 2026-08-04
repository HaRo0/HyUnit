package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves a running world cannot be wedged into manual mode with nothing to step.
 *
 * <p>{@code stepTicks} adds its steps and then raises the manual flag, so a drain that finishes in
 * between clears the flag and the caller raises it again with nothing behind it. The ticker used to
 * return early on that state forever: the world stopped advancing, and anything waiting on
 * world-thread progress — a login between {@code ConnectAccept} and {@code JoinWorld}, say — timed
 * out with nothing to say why.
 *
 * <p>Two players joining at once is what made it reachable in practice, because each join drives the
 * world when it looks stalled, and under full-suite load it often does.
 *
 * <p>{@code stepTicks(0)} produces that state exactly — zero steps added, flag raised — so the race
 * needs no timing to reproduce.
 */
class TickerWedgeTest extends HytaleServerTest {

    @Test
    void aRunningWorldSurvivesAManualFlagWithNothingPending(TestWorld world)
            throws InterruptedException {
        world.resume();

        // The wedge, without needing to win a race for it.
        world.ticker().stepTicks(0);

        // The baseline is read after settling, not before. A tick already in flight when the flag
        // went up would otherwise land between the two and read as progress, which is how the
        // first version of this test passed against the very bug it was written for.
        Thread.sleep(500);
        long before = world.tick();

        assertTrue(advancesWithin(world, before, Duration.ofSeconds(10)),
            "the world stopped advancing after manual mode was raised with no steps pending, so"
                + " anything waiting on world-thread progress would hang until its own timeout");
    }

    private static boolean advancesWithin(TestWorld world, long before, Duration timeout) {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (System.nanoTime() < deadline) {
            if (world.tick() > before) {
                return true;
            }
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return false;
    }
}
