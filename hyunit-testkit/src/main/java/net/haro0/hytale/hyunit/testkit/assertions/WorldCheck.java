package net.haro0.hytale.hyunit.testkit.assertions;

import net.haro0.hytale.hyunit.testkit.internal.WorldSettle;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;

import java.time.Duration;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The timing policy one {@code assertOnServer(world)} chain was configured with, and the two ways
 * it evaluates an assertion.
 *
 * <p>Every terminal declares its own polarity by calling either {@link #expect} or
 * {@link #expectOnce}; nothing here infers it from the method name.
 */
final class WorldCheck {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(5);

    private final TestWorld world;
    private Duration timeout = DEFAULT_TIMEOUT;
    private Duration settle;
    private int ticks;
    private boolean withinSet;
    private boolean afterSet;
    private boolean subjectChosen;

    WorldCheck(TestWorld world) {
        if (world == null) {
            throw new IllegalArgumentException("world is null");
        }
        this.world = world;
    }

    TestWorld world() {
        return world;
    }

    void stepping(int maxTicks) {
        modifier(".stepping");
        if (maxTicks <= 0) {
            throw new IllegalArgumentException(".stepping(" + maxTicks + ") is not a tick budget."
                + " A non-positive budget would leave the shared world wedged in manual mode.");
        }
        if (!world.isFrozen()) {
            throw new IllegalStateException(".stepping() is only allowed on a frozen world. On a"
                + " running one it would seize manual control and compress seconds of game time"
                + " into a handful of ticks. Call world.freeze() first.");
        }
        if (world.raw().isInThread()) {
            throw new IllegalStateException(".stepping() cannot be used from the world thread:"
                + " nothing can advance the world while the caller is holding it.");
        }
        this.ticks = maxTicks;
    }

    void within(Duration duration) {
        modifier(".within");
        requirePositive(duration, ".within");
        if (afterSet) {
            throw new IllegalStateException(".within() polls until true and .after() waits then"
                + " looks once, so only one of them can describe a single assertion.");
        }
        this.withinSet = true;
        this.timeout = duration;
        this.settle = null;
    }

    void after(Duration duration) {
        modifier(".after");
        requirePositive(duration, ".after");
        if (withinSet) {
            throw new IllegalStateException(".within() polls until true and .after() waits then"
                + " looks once, so only one of them can describe a single assertion.");
        }
        this.afterSet = true;
        this.settle = duration;
    }

    void subjectChosen() {
        this.subjectChosen = true;
    }

    /**
     * Waits for {@code holds} to accept an observation, or takes the single one {@code .after}
     * asked for.
     */
    <S> S expect(Supplier<S> observe, Predicate<S> holds, String expectation,
                 Function<S, String> describe) {
        if (settle == null) {
            return WorldSettle.until(world, observe, holds, ticks, timeout, expectation, describe);
        }
        sleep(settle);
        S observation = WorldSettle.once(world, observe, ticks, timeout);
        if (!holds.test(observation)) {
            throw new AssertionError(expectation + " " + describe.apply(observation) + " "
                + WorldSettle.state(world));
        }
        return observation;
    }

    /**
     * Evaluates {@code holds} against exactly one observation, which is what asserting absence,
     * non-change or inequality is worth: polling until an absence holds would pass on the first
     * look, before whatever is being denied had a chance to appear.
     */
    <S> void expectOnce(String terminal, Supplier<S> observe, Predicate<S> holds,
                        String expectation, Function<S, String> describe) {
        if (withinSet) {
            throw new IllegalStateException(terminal + " asserts an absence, so it is evaluated"
                + " once and never waited on — .within() would take one instant snapshot and pass"
                + " trivially. Use .after() to settle first.");
        }
        if (settle != null) {
            sleep(settle);
        }
        S observation = WorldSettle.once(world, observe, ticks, timeout);
        if (!holds.test(observation)) {
            throw new AssertionError(expectation + " " + describe.apply(observation) + " "
                + WorldSettle.state(world));
        }
    }

    /**
     * Refuses {@code .within} for a terminal that is evaluated once, without routing the
     * observation through the world thread.
     *
     * <p>The tick counter is the one thing a test can read from anywhere: it needs no drain, and
     * making it wait for one would leave the assertion about how far the world advanced unable to
     * run on a world that is not advancing — which is the only world it is ever asked about.
     */
    void rejectWithin(String terminal) {
        if (withinSet) {
            throw new IllegalStateException(terminal + " asserts an exact count, so it is evaluated"
                + " once and never waited on — a counter the world moves on its own would pass"
                + " whenever a poll happened to land on the right value. Use .after() to settle"
                + " first.");
        }
        if (settle != null) {
            sleep(settle);
        }
    }

    private void modifier(String name) {
        if (subjectChosen) {
            throw new IllegalStateException(name + "() configures the whole assertion, so it"
                + " belongs on assertOnServer(world) before the subject is chosen.");
        }
    }

    private static void requirePositive(Duration duration, String name) {
        if (duration == null) {
            throw new IllegalArgumentException(name + "(null) is not a duration.");
        }
        if (duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException(name + "(" + duration + ") is not a duration to"
                + " wait for.");
        }
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while settling before an assertion", e);
        }
    }
}
