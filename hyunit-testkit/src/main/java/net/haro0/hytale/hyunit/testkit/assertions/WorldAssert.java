package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.modules.time.WorldTimeResource;
import com.hypixel.hytale.server.core.universe.world.World;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;

import java.time.Duration;
import java.util.function.Predicate;

/**
 * Assertions about what the server holds, reached from
 * {@link HyUnitAssertions#assertOnServer(TestWorld)}.
 *
 * <p>Nothing here advances time. Every read is queued onto the world thread and waited for in
 * real time, so an assertion cannot change the thing it is describing — which also means that on a
 * frozen world with no pending steps there is nothing to drain the read, and the only answer such
 * an assertion can give is that the world is frozen. {@link #stepping} is what buys ticks for it.
 *
 * <p>Waiting depends on what is being asserted, and each terminal declares which it is rather than
 * having it inferred:
 *
 * <ul>
 *   <li><strong>Positive</strong> assertions poll until they hold or the timeout expires, five
 *       seconds by default.</li>
 *   <li><strong>Negative</strong> assertions — absence, non-change, inequality — are evaluated
 *       exactly once and never waited on. Polling until an absence holds would succeed on the
 *       first look, before whatever is being denied had a chance to appear.</li>
 * </ul>
 *
 * <p>{@link #stepping}, {@link #within} and {@link #after} configure the whole chain, so they are
 * only valid before a subject is chosen. The last call of each wins.
 */
public final class WorldAssert {

    private static final int HOURS_PER_DAY = 24;

    private final WorldCheck check;

    WorldAssert(TestWorld world) {
        this.check = new WorldCheck(world);
    }

    /**
     * Buys up to {@code maxTicks} manual ticks for this assertion, so that a frozen world can
     * still be observed and can still reach the state being waited for.
     *
     * <p>One tick is driven at a time and the observation is queued before each, so the ticks an
     * assertion consumes are a function of the test rather than of the scheduler. At most
     * {@code maxTicks + 1} are driven: the caller buys {@code maxTicks}, and one more is issued to
     * drain the observation of the last of them, which is otherwise unobservable.
     *
     * <p>Only legal on a frozen world. On a running one, seizing manual control would compress
     * over a second of game time into a handful of ticks, which is the very thing this layer
     * refuses to do.
     *
     * @param maxTicks how many ticks may be driven, which must be positive
     * @return this
     * @throws IllegalStateException if the world is not frozen, or the caller is the world thread
     */
    public WorldAssert stepping(int maxTicks) {
        check.stepping(maxTicks);
        return this;
    }

    /**
     * Polls for up to {@code timeout} instead of the default five seconds.
     *
     * <p>Rejected by negative assertions, which take one snapshot and would pass trivially however
     * long the caller was willing to wait. Use {@link #after} to settle first.
     *
     * @param timeout how long a positive assertion may keep polling
     * @return this
     */
    public WorldAssert within(Duration timeout) {
        check.within(timeout);
        return this;
    }

    /**
     * Waits {@code settle} and then looks exactly once, whatever the assertion's polarity.
     *
     * <p>This is how an absence is asserted after a settling period: {@code .within} polls until
     * something becomes true, this one lets the world get on with it and then reports what it
     * found.
     *
     * @param settle how long to wait before looking
     * @return this
     */
    public WorldAssert after(Duration settle) {
        check.after(settle);
        return this;
    }

    /**
     * Narrows to the block at a position.
     *
     * @param x the block's x
     * @param y the block's y
     * @param z the block's z
     * @return assertions about that block
     */
    public BlockAssert block(int x, int y, int z) {
        check.subjectChosen();
        return new BlockAssert(check, x, y, z);
    }

    /**
     * Narrows to the block entity at a position.
     *
     * @param x the block's x
     * @param y the block's y
     * @param z the block's z
     * @return assertions about the block entity there
     */
    public BlockEntityAssert blockEntity(int x, int y, int z) {
        check.subjectChosen();
        return new BlockEntityAssert(check, x, y, z);
    }

    /**
     * Narrows to the world's entities.
     *
     * @return assertions about them
     */
    public EntityAssert entity() {
        check.subjectChosen();
        return new EntityAssert(check);
    }

    /**
     * Narrows to items of one type lying on the ground.
     *
     * @param itemId the item's asset name, matched without regard to case
     * @return assertions about those drops
     */
    public DroppedItemAssert itemDropped(String itemId) {
        if (itemId == null) {
            throw new IllegalArgumentException("itemId is null");
        }
        check.subjectChosen();
        return new DroppedItemAssert(check, itemId);
    }

    /**
     * Asserts the chunk holding a block column is in memory, waiting for it to be loaded.
     *
     * <p>Takes <em>block</em> coordinates, like {@code TestWorld.loadChunkTicking}, so that a
     * position a test already has does not have to be converted first.
     *
     * @param blockX the x of any block in the chunk
     * @param blockZ the z of any block in the chunk
     * @return this
     */
    public WorldAssert chunkLoaded(int blockX, int blockZ) {
        check.subjectChosen();
        long index = ChunkUtil.indexChunkFromBlock(blockX, blockZ);
        check.expect(() -> check.world().raw().getChunkIfInMemory(index) != null,
            loaded -> loaded,
            "Expected the chunk at block (" + blockX + ", " + blockZ + ") to be loaded.",
            loaded -> "It is not in memory.");
        return this;
    }

    /**
     * Asserts the in-game hour of the day, waiting for it to come round.
     *
     * @param hour the hour, from 0 to 23
     * @return this
     */
    public WorldAssert hourIs(int hour) {
        check.subjectChosen();
        if (hour < 0 || hour >= HOURS_PER_DAY) {
            throw new IllegalArgumentException("hourIs(" + hour + ") is not an hour of the day.");
        }
        check.expect(() -> time().getCurrentHour(), current -> current == hour,
            "Expected the world's hour to be " + hour + ".", current -> "It is " + current + ".");
        return this;
    }

    /**
     * Asserts that the world advanced exactly {@code ticks} since {@code baseline}, which is
     * HyUnit's own headline capability and had no spelling here until now.
     *
     * <pre>{@code
     * long before = world.tick();
     * world.step(50);
     * assertOnServer(world).advancedBy(before, 50);
     * }</pre>
     *
     * <p>The baseline is a parameter rather than something captured when the chain is built. A
     * captured baseline would only work if the caller held the chain across the action, and every
     * other terminal here reads as one expression after it — a spelling that would silently compare
     * the world against itself and pass on any number.
     *
     * <p>Evaluated once, and deliberately not waited on: the counter rises on its own, so polling
     * for an exact delta passes or misses depending on when a poll lands. It is also the one
     * assertion that does not route its read through the world thread, because the tick counter
     * needs no drain — requiring one would make the assertion about a stopped world impossible to
     * run on a stopped world.
     *
     * @param baseline the tick read before the action, from {@code world.tick()}
     * @param ticks how many ticks the world should have advanced
     * @return this
     */
    public WorldAssert advancedBy(long baseline, long ticks) {
        check.subjectChosen();
        if (ticks < 0) {
            throw new IllegalArgumentException("advancedBy(" + ticks + ") is not a number of ticks.");
        }
        check.rejectWithin("advancedBy");
        long now = check.world().tick();
        long advanced = now - baseline;
        if (advanced != ticks) {
            throw new AssertionError("Expected the world to have advanced " + ticks
                + " ticks from " + baseline + ". It advanced " + advanced + ", reaching " + now
                + ".");
        }
        return this;
    }

    /**
     * Asserts the moon phase, waiting for it to come round.
     *
     * <p>How many phases there are is the world's own configuration, so what a given number means
     * is a question for the world, not for this assertion.
     *
     * @param moonPhase the phase index
     * @return this
     */
    public WorldAssert moonPhaseIs(int moonPhase) {
        check.subjectChosen();
        if (moonPhase < 0) {
            throw new IllegalArgumentException("moonPhaseIs(" + moonPhase + ") is not a phase.");
        }
        check.expect(() -> time().getMoonPhase(), current -> current == moonPhase,
            "Expected the world's moon phase to be " + moonPhase + ".",
            current -> "It is " + current + ".");
        return this;
    }

    /**
     * Asserts something this layer has no vocabulary for, waiting for it to hold.
     *
     * <p>The condition is evaluated on the world thread, which is what makes reaching into the
     * engine from it safe. It must only read: writing from here would advance the very state the
     * assertion claims to be observing.
     *
     * @param condition what the world must satisfy
     * @param description what {@code condition} means, quoted back in the failure message
     * @return this
     */
    public WorldAssert matching(Predicate<World> condition, String description) {
        check.subjectChosen();
        if (condition == null) {
            throw new IllegalArgumentException("condition is null");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("A description is what makes this assertion's"
                + " failure readable, so it cannot be blank.");
        }
        check.expect(() -> condition.test(check.world().raw()), held -> held,
            "Expected the world to satisfy: " + description + ".",
            held -> "It does not.");
        return this;
    }

    private WorldTimeResource time() {
        return check.world().raw().getEntityStore().getStore()
            .getResource(WorldTimeResource.getResourceType());
    }
}
