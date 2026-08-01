package net.haro0.hytale.hyunit.testkit.internal;

import java.time.Duration;
import java.util.concurrent.Future;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Waits for an observation to satisfy a condition, and says why when it never does.
 *
 * <p>Observing is split into three phases — submit, advance, collect — because the order between
 * them is the whole difficulty. World state is only readable from inside a tick, so an observation
 * has to be <em>queued before</em> the tick that drains it; a waiter that blocks on the observation
 * first can never issue that tick. Submitting and collecting are therefore separate parameters
 * rather than one snapshot supplier.
 *
 * <p>Nothing here names a world, a player or a packet. That is deliberate: it is what lets the
 * whole class be tested without booting a server.
 *
 * <p>Internal: not published API, and not subject to the compatibility promise.
 */
public final class Settle {

    private static final long POLL_MILLIS = 5;

    private Settle() {
    }

    /**
     * Polls until {@code holds} accepts an observation, and throws if it never does.
     *
     * <p>There are four terminal outcomes and they are kept distinct, because each one asks the
     * caller to do something different:
     *
     * <ul>
     *   <li><strong>Held</strong> — the accepted observation is returned.</li>
     *   <li><strong>Nothing can change it</strong> — {@code canStillChange} said no. Waiting longer
     *       would only spend the timeout to reach the same answer.</li>
     *   <li><strong>Budget exhausted</strong> — {@code maxAdvances} advances were spent and the
     *       condition is still false. Reported in the caller's own currency: the ticks it asked
     *       for, which is {@code maxAdvances - 1}, never the advances actually issued.</li>
     *   <li><strong>Timed out</strong> — the deadline passed with something still able to change.
     *       </li>
     * </ul>
     *
     * <p>With a live budget the loop runs {@code submit; advance(1); collect; check} once per
     * iteration. One tick at a time, so the ticks a test consumes are a function of the test and
     * not of the scheduler, and the submission always precedes the tick that drains it. A budget of
     * {@code n + 1} is what lets an assertion see the effect of the {@code n}-th tick it bought:
     * that effect is only observable by a submission drained at the start of the tick after it.
     *
     * <p>{@code canStillChange} is not consulted at all while a budget is live — exhaustion is the
     * answer there, and it is a more useful one than "nothing was going to change it". Without a
     * budget it is consulted after every observation, and before the first one only when
     * {@code failFastBeforeFirstSubmit} says so. That flag exists because the two sides differ:
     * submitting to a stopped world blocks on a task nothing will drain, while reading a bot's
     * inbox is a copy of an in-memory list that outlives the connection. Failing fast on a closed
     * connection would fail exactly the tests that assert on what arrived before it closed.
     *
     * @param submit queues an observation and returns immediately
     * @param collect extracts a submitted observation, called only once it has completed
     * @param holds whether an observation is the one being waited for
     * @param canStillChange whether anything could still make a further observation differ
     * @param failFastBeforeFirstSubmit whether to consult {@code canStillChange} before observing
     * @param advance drives that many advances and waits for them, or null when none may be driven
     * @param maxAdvances how many advances may be spent, 0 for none
     * @param diagnosis the state to report on any failure
     * @param timeout the one deadline, covering the waiting for every phase
     * @param <S> the observation type
     * @return the first observation {@code holds} accepted
     * @throws AssertionError if the condition never holds, however that came about
     * @throws IllegalArgumentException if {@code maxAdvances} is negative
     */
    public static <S> S until(Supplier<Future<S>> submit,
                              Function<Future<S>, S> collect,
                              Predicate<S> holds,
                              BooleanSupplier canStillChange,
                              boolean failFastBeforeFirstSubmit,
                              IntConsumer advance,
                              int maxAdvances,
                              Supplier<String> diagnosis,
                              Duration timeout) {
        if (maxAdvances < 0) {
            throw new IllegalArgumentException("maxAdvances must not be negative: " + maxAdvances);
        }
        boolean stepping = advance != null && maxAdvances > 0;
        long deadline = System.nanoTime() + timeout.toNanos();

        if (!stepping && failFastBeforeFirstSubmit && !canStillChange.getAsBoolean()) {
            throw failure(unchangeable(), diagnosis);
        }

        int advancesSpent = 0;
        while (true) {
            Future<S> pending = submit.get();
            if (stepping) {
                advance.accept(1);
                advancesSpent++;
            }
            S observation = collect.apply(awaitDrained(pending, deadline, diagnosis));
            if (holds.test(observation)) {
                return observation;
            }
            if (stepping) {
                if (advancesSpent >= maxAdvances) {
                    throw failure("The condition is still false after " + (maxAdvances - 1)
                        + " ticks.", diagnosis);
                }
            } else {
                if (!canStillChange.getAsBoolean()) {
                    throw failure(unchangeable(), diagnosis);
                }
                sleepQuietly();
            }
            if (System.nanoTime() >= deadline) {
                throw failure("The condition is still false after " + timeout + ".", diagnosis);
            }
        }
    }

    private static <S> Future<S> awaitDrained(Future<S> pending, long deadline,
                                              Supplier<String> diagnosis) {
        while (!pending.isDone()) {
            if (System.nanoTime() >= deadline) {
                throw failure("The observation was never taken: it was still queued when the"
                    + " budget ran out.", diagnosis);
            }
            sleepQuietly();
        }
        return pending;
    }

    private static String unchangeable() {
        return "Nothing can change the observation, so the condition can never become true.";
    }

    private static AssertionError failure(String message, Supplier<String> diagnosis) {
        return new AssertionError(message + " " + diagnosis.get());
    }

    private static void sleepQuietly() {
        try {
            Thread.sleep(POLL_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while settling", e);
        }
    }
}
