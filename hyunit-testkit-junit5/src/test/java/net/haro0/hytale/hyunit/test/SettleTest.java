package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.internal.Settle;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Holds {@link Settle} to its four terminal outcomes, with no server anywhere.
 *
 * <p>{@code Settle} names no world, no player and no packet, so everything it does is reachable
 * through plain suppliers and predicates. That is the only reason the waiter behind every server-side
 * assertion can be tested at all: driving these cases against a live world would mean freezing the
 * shared server and advancing it by thousands of ticks to outlast a single wait.
 */
class SettleTest {

    private static final String DIAGNOSIS = "world=default, stepManual=true";

    private static final Supplier<String> DIAGNOSE = () -> DIAGNOSIS;

    @Test
    void failsBeforeSubmittingWhenNothingCanChangeAndFailFastIsOn() {
        AtomicInteger submits = new AtomicInteger();

        AssertionError failed = assertThrows(AssertionError.class, () -> Settle.until(
            counting(submits, "ignored"), SettleTest::drained, observation -> true,
            () -> false, true, null, 0, DIAGNOSE, Duration.ofSeconds(10)));

        assertEquals(0, submits.get(),
            "Fail-fast exists so a submission that nothing will drain is never made.");
        assertTrue(failed.getMessage().contains("Nothing can change the observation"),
            failed.getMessage());
        assertTrue(failed.getMessage().contains(DIAGNOSIS), failed.getMessage());
    }

    @Test
    void observesOnceBeforeGivingUpWhenFailFastIsOff() {
        AtomicInteger submits = new AtomicInteger();

        assertThrows(AssertionError.class, () -> Settle.until(
            counting(submits, "ignored"), SettleTest::drained, observation -> false,
            () -> false, false, null, 0, DIAGNOSE, Duration.ofSeconds(10)));

        assertEquals(1, submits.get(),
            "Without fail-fast the subject is observed once before anything is decided.");
    }

    @Test
    void passesOnWhatWasObservedAfterNothingCouldChangeItAnyMore() {
        AtomicInteger submits = new AtomicInteger();

        String settled = Settle.until(counting(submits, "already here"), SettleTest::drained,
            observation -> observation.equals("already here"), () -> false, false, null, 0,
            DIAGNOSE, Duration.ofSeconds(10));

        assertEquals("already here", settled,
            "A bot's inbox outlives its connection, so a closed connection must not fail an"
                + " assertion about what arrived before it closed.");
        assertEquals(1, submits.get());
    }

    @Test
    void steppingObservesTheEffectOfTheLastTickItBought() {
        TickModel ticks = new TickModel();

        int settled = Settle.until(ticks.submit(), SettleTest::drained, observation -> observation >= 1,
            () -> true, true, ticks.advance(), 2, DIAGNOSE, Duration.ofSeconds(10));

        assertEquals(1, settled, "stepping(1) must see the state after the tick it bought.");
        assertEquals(2, ticks.elapsed(),
            "stepping(n) spends n + 1 advances: n bought, and one to drain the observation of the"
                + " n-th.");
    }

    @Test
    void budgetExhaustionIsATerminalOfItsOwn() {
        TickModel ticks = new TickModel();
        long start = System.nanoTime();

        AssertionError failed = assertThrows(AssertionError.class, () -> Settle.until(
            ticks.submit(), SettleTest::drained, observation -> observation >= 2,
            () -> true, true, ticks.advance(), 2, DIAGNOSE, Duration.ofSeconds(10)));

        assertTrue(System.nanoTime() - start < Duration.ofSeconds(1).toNanos(),
            "Exhaustion must end the wait, not leave it running out the timeout.");
        assertTrue(failed.getMessage().contains("still false after 1 ticks"),
            "The failure reports the ticks the caller asked for, not the advances spent: "
                + failed.getMessage());
        assertFalse(failed.getMessage().contains("PT10S"), failed.getMessage());
        assertEquals(2, ticks.elapsed());
    }

    @Test
    void timesOutWhileTheSubjectCanStillChange() {
        AtomicInteger submits = new AtomicInteger();

        AssertionError failed = assertThrows(AssertionError.class, () -> Settle.until(
            counting(submits, "ignored"), SettleTest::drained, observation -> false,
            () -> true, true, null, 0, DIAGNOSE, Duration.ofMillis(50)));

        assertTrue(failed.getMessage().contains("PT0.05S"), failed.getMessage());
        assertTrue(failed.getMessage().contains(DIAGNOSIS), failed.getMessage());
        assertTrue(submits.get() > 1, "A live subject is polled, not observed once.");
    }

    @Test
    void aRunningWorldHandedManualStepsIsNotFrozenYetCanStillChange() {
        TickerState stopped = new TickerState(true, true, 0);
        TickerState steppingWhileRunning = new TickerState(true, false, 2);

        assertTrue(stopped.frozen());
        assertFalse(stopped.canStillChange());
        assertFalse(steppingWhileRunning.frozen(),
            "stepTicks sets stepManual on a world the engine is still ticking, which is why"
                + " isFrozen() reads keepManual and not stepManual.");
        assertTrue(steppingWhileRunning.canStillChange());

        AtomicInteger submits = new AtomicInteger();
        AssertionError onAStoppedWorld = assertThrows(AssertionError.class, () -> Settle.until(
            counting(submits, "ignored"), SettleTest::drained, observation -> false,
            stopped::canStillChange, true, null, 0, DIAGNOSE, Duration.ofSeconds(10)));
        assertEquals(0, submits.get());
        assertTrue(onAStoppedWorld.getMessage().contains("Nothing can change the observation"),
            onAStoppedWorld.getMessage());

        AssertionError whileStepsArePending = assertThrows(AssertionError.class, () -> Settle.until(
            counting(submits, "ignored"), SettleTest::drained, observation -> false,
            steppingWhileRunning::canStillChange, true, null, 0, DIAGNOSE, Duration.ofMillis(50)));
        assertTrue(whileStepsArePending.getMessage().contains("PT0.05S"),
            "Pending steps will drain the observation, so this one is worth waiting for: "
                + whileStepsArePending.getMessage());
        assertTrue(submits.get() > 0);
    }

    private static Supplier<Future<String>> counting(AtomicInteger submits, String observation) {
        return () -> {
            submits.incrementAndGet();
            return CompletableFuture.completedFuture(observation);
        };
    }

    private static <S> S drained(Future<S> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (ExecutionException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * A world that only advances when it is stepped, observed the way the engine observes: a queued
     * read is drained at the start of a tick, <em>before</em> that tick's systems run, so it reports
     * how many ticks had already finished when it was submitted.
     */
    private static final class TickModel {

        private final AtomicInteger elapsed = new AtomicInteger();

        private final List<CompletableFuture<Integer>> queued = new ArrayList<>();

        Supplier<Future<Integer>> submit() {
            return () -> {
                CompletableFuture<Integer> observation = new CompletableFuture<>();
                queued.add(observation);
                return observation;
            };
        }

        IntConsumer advance() {
            return count -> {
                int beforeThisTick = elapsed.get();
                queued.forEach(observation -> observation.complete(beforeThisTick));
                queued.clear();
                elapsed.addAndGet(count);
            };
        }

        int elapsed() {
            return elapsed.get();
        }
    }

    /**
     * The ticker state {@code TestWorld.isFrozen()} and the world-side {@code canStillChange} read.
     * Modelled rather than driven through a real {@code WorldTicker}, whose constructor would
     * resolve Hytale's {@code World} and run its static initialisers; this test belongs to the
     * server-free guard set.
     */
    private record TickerState(boolean stepManual, boolean keepManual, int pendingSteps) {

        boolean frozen() {
            return keepManual;
        }

        boolean canStillChange() {
            return !(stepManual && pendingSteps == 0);
        }
    }
}
