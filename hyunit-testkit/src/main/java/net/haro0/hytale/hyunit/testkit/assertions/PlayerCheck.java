package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.internal.Settle;
import net.haro0.hytale.hyunit.testkit.internal.WorldSettle;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The timing policy one {@code assertOnServer(player)} or {@code assertOnBot(player)} chain was
 * configured with, and the four ways it evaluates an assertion.
 *
 * <p>Polarity is the world's rule unchanged — {@link #expect} and {@link #expectInStore} wait,
 * {@link #expectOnce} and {@link #expectInStoreOnce} look once — and every terminal declares its
 * own rather than having it inferred.
 *
 * <p>The second axis is where the answer lives, and it is the reason there are four rather than
 * two. The entity store is only readable from inside a tick, so a position, an inventory or a
 * component goes through {@link WorldSettle} and is what {@code .stepping} buys ticks for. Whether
 * the player joined, which permissions the server holds for its uuid, and what its inbox received
 * are all answerable from the caller's own thread, so those are read directly and a frozen world
 * neither delays nor prevents them.
 */
final class PlayerCheck {

    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(5);

    private static final Object NOT_OBSERVED = new Object();

    private final TestPlayer player;
    private final Supplier<String> state;
    private Duration timeout = DEFAULT_TIMEOUT;
    private Duration settle;
    private int ticks;
    private boolean withinSet;
    private boolean afterSet;
    private boolean subjectChosen;

    PlayerCheck(TestPlayer player, Supplier<String> state) {
        if (player == null) {
            throw new IllegalArgumentException("player is null");
        }
        this.player = player;
        this.state = state;
    }

    TestPlayer player() {
        return player;
    }

    void stepping(int maxTicks) {
        modifier(".stepping");
        if (maxTicks <= 0) {
            throw new IllegalArgumentException(".stepping(" + maxTicks + ") is not a tick budget."
                + " A non-positive budget would leave the shared world wedged in manual mode.");
        }
        TestWorld world = world();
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

    void modifier(String name) {
        if (subjectChosen) {
            throw new IllegalStateException(name + "() configures the whole assertion, so it"
                + " belongs on the entry before the subject is chosen.");
        }
    }

    /**
     * The player's live component, read wherever the caller is standing.
     *
     * <p>Reaches the entity through {@code PlayerOnServer.playerRef()} rather than
     * {@code PlayerOnServer.component()}: that one drives the world until its read drains, which is
     * exactly the time-advancing an assertion must not do. Call this from inside an observation
     * handed to {@link #expectInStore}, which is what puts it on the world thread.
     */
    <T extends Component<EntityStore>> T componentOf(ComponentType<EntityStore, T> type) {
        PlayerRef ref = player.onServer().playerRef();
        if (ref == null) {
            return null;
        }
        Ref<EntityStore> reference = ref.getReference();
        if (reference == null || !reference.isValid()) {
            return null;
        }
        return reference.getStore().getComponent(reference, type);
    }

    /**
     * Waits for {@code holds} to accept an observation taken on the world thread, or takes the
     * single one {@code .after} asked for.
     */
    <S> S expectInStore(Supplier<S> observe, Predicate<S> holds, String expectation,
                        Function<S, String> describe) {
        TestWorld world = world();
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

    /** Evaluates {@code holds} against exactly one observation taken on the world thread. */
    <S> void expectInStoreOnce(String terminal, Supplier<S> observe, Predicate<S> holds,
                               String expectation, Function<S, String> describe) {
        waitingRejected(terminal);
        TestWorld world = world();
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
     * Waits for {@code holds} to accept an observation taken here and now, or takes the single one
     * {@code .after} asked for.
     *
     * <p>The observation is submitted as an already-complete future, and the connection is only
     * consulted <em>after</em> the first one. Failing fast before observing would fail every
     * assertion about what a bot received before it was disconnected, which is what a kick test
     * consists of.
     */
    <S> S expect(Supplier<S> observe, Predicate<S> holds, String expectation,
                 Function<S, String> describe) {
        if (settle != null) {
            sleep(settle);
            S observation = observe.get();
            if (!holds.test(observation)) {
                throw new AssertionError(expectation + " " + describe.apply(observation) + " "
                    + state.get());
            }
            return observation;
        }
        Object[] last = {NOT_OBSERVED};
        return Settle.until(
            () -> CompletableFuture.completedFuture(observe.get()),
            PlayerCheck::collect,
            observation -> {
                last[0] = observation;
                return holds.test(observation);
            },
            player::isConnected,
            false,
            null,
            0,
            () -> diagnose(expectation, describe, last[0]),
            timeout);
    }

    /**
     * Evaluates {@code holds} against exactly one observation taken here and now, which is what
     * asserting absence, non-change or inequality is worth: polling until an absence holds would
     * pass on the first look, before whatever is being denied had a chance to appear.
     */
    <S> void expectOnce(String terminal, Supplier<S> observe, Predicate<S> holds,
                        String expectation, Function<S, String> describe) {
        waitingRejected(terminal);
        if (settle != null) {
            sleep(settle);
        }
        S observation = observe.get();
        if (!holds.test(observation)) {
            throw new AssertionError(expectation + " " + describe.apply(observation) + " "
                + state.get());
        }
    }

    private TestWorld world() {
        return TestServer.get().world();
    }

    private void waitingRejected(String terminal) {
        if (withinSet) {
            throw new IllegalStateException(terminal + " asserts an absence, so it is evaluated"
                + " once and never waited on — .within() would take one instant snapshot and pass"
                + " trivially. Use .after() to settle first.");
        }
    }

    private <S> String diagnose(String expectation, Function<S, String> describe, Object last) {
        if (last == NOT_OBSERVED) {
            return expectation + " Nothing was ever observed. " + state.get();
        }
        @SuppressWarnings("unchecked")
        S observation = (S) last;
        return expectation + " " + describe.apply(observation) + " " + state.get();
    }

    private static <S> S collect(Future<S> pending) {
        try {
            return pending.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while observing the server", e);
        } catch (ExecutionException e) {
            throw new AssertionError("A read this assertion took failed.", e.getCause());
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
