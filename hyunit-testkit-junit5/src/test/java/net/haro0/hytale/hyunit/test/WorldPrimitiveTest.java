package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Pins the split between waiting and driving, which is the whole of {@code TestWorld}'s contract and
 * the one thing a caller cannot see from a call site.
 *
 * <p>{@code call} used to drive the world. It was the only primitive that worked on a frozen world,
 * and three internal callers depended on that — so the change that made it wait had to keep a
 * driving form for them and prove the waiting form really does not drive.
 *
 * <p><strong>A freeze does not take hold instantly.</strong> The engine's in-flight tick still
 * drains one queued task after {@code stepManual} flips, so every frozen-world assertion here proves
 * quiescence first by waiting until a read actually expires. Measured, not assumed: a probe on a
 * world reporting {@code frozen=true pending=0} drained one read without the tick counter moving.
 */
class WorldPrimitiveTest extends HytaleServerTest {

    private static final Duration BRIEF = Duration.ofMillis(250);

    @Test
    void waitingCostsNoTicksAndRefusesRatherThanDrive(TestWorld world) {
        world.resume();
        world.freeze();
        try {
            awaitQuiescence(world);
            long before = world.tick();

            assertThrows(AssertionError.class, () -> world.call(() -> 1, BRIEF),
                "On a world nothing is ticking, a waiting read has nothing to drain it and must"
                    + " fail rather than quietly step the world to satisfy itself.");

            assertEquals(before, world.tick(),
                "Failing must cost no ticks either — a read that stepped on its way out would break"
                    + " the same promise more subtly.");
        } finally {
            world.resume();
        }
    }

    @Test
    void drivingWorksWhereWaitingCannot(TestWorld world) {
        world.resume();
        world.freeze();
        try {
            awaitQuiescence(world);

            assertEquals(7, world.callDrivingTheWorld(() -> 7),
                "The driving form exists for exactly the world the waiting form refuses.");
        } finally {
            world.resume();
        }
    }

    @Test
    void bothEvaluateInlineOnTheWorldThread(TestWorld world) {
        // WorldSettle guards with isInThread() and then calls through. Without an inline branch the
        // world thread would post to its own queue and wait for a tick it is itself holding up.
        boolean[] reached = {false, false};
        world.callDrivingTheWorld(() -> {
            reached[0] = world.raw().isInThread();
            reached[1] = world.call(() -> Boolean.TRUE, BRIEF);
            return null;
        });

        assertTrue(reached[0], "The task must actually run on the world thread for this to mean"
            + " anything.");
        assertTrue(reached[1], "A nested call from the world thread must evaluate inline. If it"
            + " queued instead, this would have deadlocked until the timeout.");
    }

    @Test
    void writingWaitsAndSoRefusesAFrozenWorld(TestWorld world) {
        world.resume();
        world.freeze();
        try {
            awaitQuiescence(world);

            assertThrows(AssertionError.class,
                () -> world.setBlock(0, 180, 0, "Blocks_Stone"),
                "Writes wait like everything else, so a frozen world refuses them. One rule, and"
                    + " the caller steps first if it means to change a stopped world.");
        } finally {
            world.resume();
        }
    }

    @Test
    void theDescribingWaitFailsFastOnAFrozenWorldAndReportsAdvancedZero(TestWorld world) {
        world.resume();
        world.freeze();
        try {
            awaitQuiescence(world);

            long startNanos = System.nanoTime();
            AssertionError error = assertThrows(AssertionError.class,
                () -> world.awaitUntil(() -> false, "a condition that never holds",
                    Duration.ofSeconds(30)),
                "A frozen, quiesced world can no longer change the observation, so the wait must"
                    + " give up immediately rather than spend the full timeout.");
            long elapsedNanos = System.nanoTime() - startNanos;

            assertTrue(elapsedNanos < Duration.ofSeconds(2).toNanos(),
                "Fail-fast against a 30-second timeout must return in well under 2 seconds, or"
                    + " this is only measuring the timeout expiring.");
            assertTrue(error.getMessage().contains("a condition that never holds"),
                "The failure must quote back what was being waited for.");
            assertTrue(error.getMessage().contains("advanced=0"),
                "A frozen, quiesced world drains nothing, so the wait must report zero ticks.");
            assertTrue(error.getMessage().contains("frozen=true"),
                "The failure must report the ticker state that explains why nothing could change.");
        } finally {
            world.resume();
        }
    }

    @Test
    void loadingChunksStillDrivesAFrozenWorld(TestWorld world) {
        world.resume();
        world.freeze();
        try {
            awaitQuiescence(world);
            long before = world.tick();

            world.loadChunkTicking(96, 96);

            assertTrue(world.tick() > before,
                "loadChunkTicking is a time-advancer: generation completes on a callback only a"
                    + " ticking world runs. If it started waiting it would throw on its own first"
                    + " line, before reaching the loop that would have satisfied it.");
        } finally {
            world.resume();
        }
    }

    /** Reads until a read expires, the only proof that a freeze has actually taken hold. */
    private static void awaitQuiescence(TestWorld world) {
        for (int attempt = 0; attempt < 5; attempt++) {
            try {
                world.call(() -> 0, BRIEF);
            } catch (AssertionError expired) {
                return;
            }
        }
        fail("The world kept draining reads after a freeze, so nothing here would be measuring the"
            + " frozen case it claims to.");
    }
}
