package net.haro0.hytale.hyunit.testkit.internal;

import com.hypixel.hytale.logger.sentry.SkipSentryException;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Binds {@link Settle}'s subject-agnostic loop to a world.
 *
 * <p>{@link Settle} names no world on purpose, so something has to supply the three phases for one:
 * what submitting an observation means, what may advance it, and what to report when it never
 * holds. That is all this class is.
 *
 * <p>Submitting is separated from collecting because a world-thread read is only drained by a
 * tick, so the read has to be queued <em>before</em> the tick that drains it.
 * {@link TestWorld#call} is one blocking call and cannot express that order, so the submission is
 * made here against the world's own executor — the same queue {@code read} posts to, and equally
 * incapable of advancing time.
 *
 * <p>Internal: not published API, and not subject to the compatibility promise.
 */
public final class WorldSettle {

    private static final Object NOT_OBSERVED = new Object();

    private WorldSettle() {
    }

    /**
     * Polls the world until {@code holds} accepts an observation of it.
     *
     * @param world the world to observe
     * @param observe the read, run on the world thread
     * @param holds whether an observation is the one being waited for
     * @param ticks manual ticks the caller bought, 0 for none
     * @param timeout the one deadline
     * @param expectation what the caller asked for, reported on failure
     * @param describe renders an observation for the failure message
     * @param <S> the observation type
     * @return the first accepted observation
     */
    public static <S> S until(TestWorld world, Supplier<S> observe, Predicate<S> holds, int ticks,
                              Duration timeout, String expectation, Function<S, String> describe) {
        if (world.raw().isInThread()) {
            S inline = world.call(observe, timeout);
            if (!holds.test(inline)) {
                throw new AssertionError(expectation + " " + describe.apply(inline) + " "
                    + state(world));
            }
            return inline;
        }
        Object[] last = {NOT_OBSERVED};
        return Settle.until(
            () -> submit(world, observe),
            collect(world),
            observation -> {
                last[0] = observation;
                return holds.test(observation);
            },
            () -> canStillChange(world),
            true,
            ticks > 0 ? advance(world, timeout) : null,
            ticks > 0 ? ticks + 1 : 0,
            () -> diagnose(world, expectation, describe, last[0]),
            timeout);
    }

    /**
     * Takes exactly one observation, after spending whatever manual ticks the caller bought.
     *
     * <p>What "evaluated once" fixes is the number of observations, not when it happens, so a
     * budget is spent first and the single snapshot is taken of the world that budget produced.
     *
     * @param world the world to observe
     * @param observe the read, run on the world thread
     * @param ticks manual ticks the caller bought, 0 for none
     * @param timeout the one deadline
     * @param <S> the observation type
     * @return the observation
     */
    public static <S> S once(TestWorld world, Supplier<S> observe, int ticks, Duration timeout) {
        if (world.raw().isInThread()) {
            return world.call(observe, timeout);
        }
        IntConsumer advance = ticks > 0 ? advance(world, timeout) : null;
        if (advance != null) {
            advance.accept(ticks);
        }
        return Settle.until(
            () -> submit(world, observe),
            collect(world),
            observation -> true,
            () -> canStillChange(world),
            true,
            advance,
            advance == null ? 0 : 1,
            () -> state(world),
            timeout);
    }

    /**
     * Polls a condition in real time until it holds, and diagnoses the world when it never does.
     *
     * <p>Unlike the two above, the condition is evaluated on the caller's own thread rather than
     * queued to the world, so {@link Settle} is handed an already-complete future every time. That
     * is also why nothing is consulted before the first observation: a condition that is already
     * true must not be failed on account of a world it may have nothing to do with.
     *
     * @param world the world to report on when the condition never holds
     * @param condition polled until it holds
     * @param description what {@code condition} means, quoted back on failure
     * @param timeout the one deadline
     */
    public static void condition(TestWorld world, BooleanSupplier condition, String description,
                                 Duration timeout) {
        long startTick = world.tick();
        Settle.until(
            () -> CompletableFuture.completedFuture(condition.getAsBoolean()),
            collect(world),
            held -> held,
            () -> canStillChange(world),
            false,
            null,
            0,
            () -> "Waited for: " + description + ". advanced=" + (world.tick() - startTick)
                + " ticks while waiting, " + state(world),
            timeout);
    }

    /**
     * The world's tick control as a failure message reads it.
     *
     * @param world the world to describe
     * @return a one-line rendering of what would have had to change for the wait to end
     */
    public static String state(TestWorld world) {
        WorldTicker ticker = world.ticker();
        return "[world '" + world.raw().getName() + "' tick=" + world.tick()
            + ", frozen=" + world.isFrozen()
            + ", stepManual=" + ticker.stepManual()
            + ", pendingSteps=" + ticker.pendingSteps()
            + ", callerIsWorldThread=" + world.raw().isInThread() + "]";
    }

    private static <S> Future<S> submit(TestWorld world, Supplier<S> observe) {
        try {
            return CompletableFuture.supplyAsync(observe, world.raw());
        } catch (SkipSentryException e) {
            throw new AssertionError("World '" + world.raw().getName() + "' is no longer accepting"
                + " tasks, so an assertion can never observe it. " + state(world), e);
        }
    }

    private static <S> Function<Future<S>, S> collect(TestWorld world) {
        return pending -> {
            try {
                return pending.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted while observing the world", e);
            } catch (ExecutionException e) {
                throw new AssertionError("A read this assertion submitted to the world thread"
                    + " failed. " + state(world), e.getCause());
            }
        };
    }

    private static IntConsumer advance(TestWorld world, Duration timeout) {
        return ticks -> {
            long start = world.tick();
            world.ticker().stepTicks(ticks);
            if (!world.tryAwaitUntil(() -> world.tick() >= start + ticks, timeout)) {
                throw new AssertionError("A tick bought by .stepping() did not complete within "
                    + timeout + ". " + state(world));
            }
        };
    }

    private static boolean canStillChange(TestWorld world) {
        WorldTicker ticker = world.ticker();
        return !(ticker.stepManual() && ticker.pendingSteps() == 0);
    }

    private static <S> String diagnose(TestWorld world, String expectation,
                                       Function<S, String> describe, Object last) {
        if (last == NOT_OBSERVED) {
            return expectation + " Nothing was ever observed. " + state(world);
        }
        @SuppressWarnings("unchecked")
        S observation = (S) last;
        return expectation + " " + describe.apply(observation) + " " + state(world);
    }
}
