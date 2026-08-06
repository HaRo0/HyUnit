package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.server.core.modules.entitystats.EntityStatMap;
import com.hypixel.hytale.server.core.modules.entitystats.EntityStatValue;

/**
 * Assertions about one of a player's stats, reached from {@link PlayerAssert#stat}.
 *
 * <p>The stat is resolved to its index once, when {@code stat(name)} is called, and never by name
 * again. {@code EntityStatMap.get(String)} is deprecated in the engine for exactly that reason —
 * it resolves the name on every read — and the index is stable for the life of the server.
 *
 * <p>Values are floats, so {@link #is} takes a tolerance rather than pretending equality is
 * meaningful. {@link #isAtLeast} and {@link #isAtMost} need none and are usually what a test
 * actually means: a mod that heals has to raise health, not land it on a particular number.
 */
public final class StatAssert {

    private final PlayerCheck check;
    private final String name;
    private final int index;

    StatAssert(PlayerCheck check, String name, int index) {
        this.check = check;
        this.name = name;
        this.index = index;
    }

    /**
     * Asserts the stat is within {@code tolerance} of a value, waiting for it to get there.
     *
     * @param value the value it must reach
     * @param tolerance how far off still counts, which must not be negative
     * @return this
     */
    public StatAssert is(double value, double tolerance) {
        if (tolerance < 0) {
            throw new IllegalArgumentException("is(" + value + ", " + tolerance + ") has a negative"
                + " tolerance, which no value can be within.");
        }
        check.expectInStore(this::observe,
            stat -> stat.present() && Math.abs(stat.value() - value) <= tolerance,
            "Expected '" + name + "' to be " + value + " (±" + tolerance + ").", this::describe);
        return this;
    }

    /**
     * Asserts the stat is at least {@code minimum}, waiting for it to rise to it.
     *
     * @param minimum the lowest value that passes
     * @return this
     */
    public StatAssert isAtLeast(double minimum) {
        check.expectInStore(this::observe, stat -> stat.present() && stat.value() >= minimum,
            "Expected '" + name + "' to be at least " + minimum + ".", this::describe);
        return this;
    }

    /**
     * Asserts the stat is at most {@code maximum}, waiting for it to fall to it.
     *
     * @param maximum the highest value that passes
     * @return this
     */
    public StatAssert isAtMost(double maximum) {
        check.expectInStore(this::observe, stat -> stat.present() && stat.value() <= maximum,
            "Expected '" + name + "' to be at most " + maximum + ".", this::describe);
        return this;
    }

    /**
     * Asserts the stat is at its maximum, waiting for it to get there.
     *
     * <p>The maximum is the one the entity carries, not a constant: it moves with whatever
     * modifiers are on the entity, which is why this is a terminal of its own rather than
     * {@code isAtLeast} with a number a test had to know.
     *
     * @return this
     */
    public StatAssert isFull() {
        check.expectInStore(this::observe, stat -> stat.present() && stat.value() >= stat.max(),
            "Expected '" + name + "' to be full.", this::describe);
        return this;
    }

    /**
     * Reaches the entity through {@code componentOf}, which is already on the world thread — never
     * through {@code PlayerOnServer.component}, whose own timeout would stack on this check's.
     */
    private Stat observe() {
        EntityStatMap stats = check.componentOf(EntityStatMap.getComponentType());
        if (stats == null) {
            return new Stat(false, 0, 0, 0);
        }
        EntityStatValue value = stats.get(index);
        if (value == null) {
            return new Stat(false, 0, 0, 0);
        }
        return new Stat(true, value.get(), value.getMin(), value.getMax());
    }

    private String describe(Stat stat) {
        if (!stat.present()) {
            return "The server holds no '" + name + "' for them.";
        }
        return "It is " + stat.value() + ", between " + stat.min() + " and " + stat.max() + ".";
    }

    private record Stat(boolean present, float value, float min, float max) {
    }
}
