package net.haro0.hytale.hyunit.testkit.world;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.logger.sentry.SkipSentryException;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockComponentChunk;
import com.hypixel.hytale.server.core.universe.world.chunk.WorldChunk;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import net.haro0.hytale.hyunit.testkit.internal.WorldSettle;
import net.haro0.hytale.hyunit.world.WorldTickers;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * A world under test, with deterministic control over its ticking.
 *
 * <p>Owns its {@link WorldTicker}, so callers never thread a {@code (world, ticker)} pair
 * through every call. Tick-advancing methods are {@link #step}, {@link #stepUntil} and
 * anything that drives the world thread to drain a queued task — {@link #run}, {@link #call}
 * and {@link #loadChunkTicking}. {@link #stepUntil} is the only blocking primitive.
 */
public final class TestWorld {

    private static final int STEP_BATCH = 20;

    private final World world;
    private final WorldTicker ticker;

    /**
     * Wraps an engine world and takes hold of its ticker. {@code TestServer.world()} hands out the
     * one for the world the server booted, which is the world a test wants; construct one directly
     * only to control a world the server started later.
     *
     * @param world the engine world to drive
     */
    public TestWorld(World world) {
        this.world = world;
        this.ticker = WorldTickers.of(world);
    }

    /** The underlying engine world. An escape hatch for cases this API does not cover. */
    public World raw() {
        return world;
    }

    /** The injected ticker. An escape hatch for tick control this API does not cover. */
    public WorldTicker ticker() {
        return ticker;
    }

    /**
     * How many ticks this world has run.
     *
     * <p>Readable from any thread and never blocking, which is why it is the one piece of world
     * state an assertion can take without a drain. Pair it with
     * {@code assertOnServer(world).advancedBy(before, n)} to assert an exact advance.
     *
     * @return the tick count
     */
    public long tick() {
        return world.getTick();
    }

    /** Stops the engine advancing this world on its own, leaving it under manual control. */
    public TestWorld freeze() {
        ticker.stopBaseTicks();
        return this;
    }

    /** Returns the world to normal engine ticking and discards any queued manual ticks. */
    public TestWorld resume() {
        ticker.resumeBaseTicks();
        return this;
    }

    /**
     * Whether base ticking is stopped, so this world advances only when {@link #step} drives it.
     *
     * <p>Reports the state {@link #freeze} and {@link #resume} switch between, not whether ticks
     * happen to be draining right now: a running world handed manual ticks is under manual control
     * for as long as they last, and is still not frozen.
     */
    public boolean isFrozen() {
        return ticker.keepManual();
    }

    /** Drives exactly {@code ticks} manual ticks and waits for them to drain. */
    public TestWorld step(int ticks) {
        long start = world.getTick();
        ticker.stepTicks(ticks);
        awaitUntil(() -> world.getTick() >= start + ticks, Duration.ofSeconds(30));
        return this;
    }

    /**
     * Steps in small batches until {@code done} holds or {@code maxTicks} have been driven.
     * Use for work that completes on game time or on other threads, rather than guessing a
     * tick count.
     */
    public boolean stepUntil(BooleanSupplier done, int maxTicks) {
        int stepped = 0;
        while (stepped < maxTicks) {
            if (done.getAsBoolean()) {
                return true;
            }
            int n = Math.min(STEP_BATCH, maxTicks - stepped);
            step(n);
            stepped += n;
        }
        return done.getAsBoolean();
    }

    /** Polls {@code condition} in real time, without driving ticks. */
    public void awaitUntil(BooleanSupplier condition, Duration timeout) {
        if (!tryAwaitUntil(condition, timeout)) {
            throw new AssertionError("Condition not met within " + timeout);
        }
    }

    /**
     * Polls {@code condition} in real time, without driving ticks, and says what was being waited
     * for when it never holds.
     *
     * <p>The escape hatch for what the assertion layer has no vocabulary for, and it fails the way
     * that layer does: {@code description} is quoted back, this world's tick control is reported
     * beside it, and a world that can no longer advance ends the wait immediately instead of
     * spending the whole timeout arriving at the same answer.
     *
     * <p>{@link #awaitUntil(BooleanSupplier, Duration)} deliberately does none of that and must
     * stay as it is. {@link #step} calls it, so a version that gave up on a world nothing was
     * currently advancing would abandon precisely the frozen world {@code step} exists to drive.
     *
     * @param condition polled until it holds
     * @param description what {@code condition} means, quoted back in the failure message
     * @param timeout how long to keep polling
     * @throws AssertionError if the condition never holds
     */
    public void awaitUntil(BooleanSupplier condition, String description, Duration timeout) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("A description is what this overload adds over the"
                + " two-argument one, so it cannot be blank.");
        }
        WorldSettle.condition(this, condition, description, timeout);
    }

    /**
     * Like {@link #awaitUntil(BooleanSupplier, Duration)} but reports the outcome instead of
     * failing, so the caller can assert
     * with a message of its own. Use this when waiting on something the server sends on its own
     * schedule — keepalives, player-list announcements — where stepping ticks can outrun delivery.
     *
     * @param condition polled until it holds
     * @param timeout how long to keep polling
     * @return true if {@code condition} held before the timeout
     */
    public boolean tryAwaitUntil(BooleanSupplier condition, Duration timeout) {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                return false;
            }
            sleepQuietly(5);
        }
        return true;
    }

    /**
     * Waits until the tick counter has been unchanged for {@code stable}, then returns it.
     * Confirms a {@link #freeze} has actually taken effect before a race-free baseline is read.
     */
    public long awaitStableTick(Duration stable, Duration timeout) {
        long deadline = System.nanoTime() + timeout.toNanos();
        long last = world.getTick();
        long stableSince = System.nanoTime();
        while (true) {
            sleepQuietly(10);
            long now = world.getTick();
            if (now != last) {
                last = now;
                stableSince = System.nanoTime();
            } else if (System.nanoTime() - stableSince >= stable.toNanos()) {
                return now;
            }
            if (System.nanoTime() > deadline) {
                throw new AssertionError("World tick did not stabilize within " + timeout
                    + " — is the world frozen?");
            }
        }
    }

    /** Runs {@code task} on the world thread, driving ticks until it completes. */
    public TestWorld run(Runnable task) {
        call(() -> {
            task.run();
            return null;
        });
        return this;
    }

    /** Runs {@code task} on the world thread and returns its result. */
    public <T> T call(Supplier<T> task) {
        CompletableFuture<T> future = CompletableFuture.supplyAsync(task, world);
        if (!stepUntil(future::isDone, 2_000)) {
            throw new AssertionError("World task did not complete within budget");
        }
        return future.join();
    }

    /**
     * Runs {@code task} on the world thread and returns its result <strong>without driving a single
     * tick</strong>, waiting in real time for a tick something else produces.
     *
     * <p>The counterpart to {@link #call}, which steps the world until its task drains. Use this to
     * read server state in an assertion, where advancing time would change the very thing being
     * asserted. On a frozen world with no pending steps nothing drains the queue, so the wait there
     * can only expire.
     *
     * <p>Called on the world thread the task is evaluated inline, and inline is <strong>one-shot
     * </strong>: no waiting and no stepping happen, because the caller is holding the thread that
     * would have to do either.
     *
     * @param task the read to run on the world thread
     * @param timeout how long to wait for a tick to drain it
     * @param <T> what the read returns
     * @return the result of {@code task}
     * @throws AssertionError if the wait expires, or if the world has stopped accepting tasks
     */
    public <T> T read(Supplier<T> task, Duration timeout) {
        if (world.isInThread()) {
            return task.get();
        }
        CompletableFuture<T> future;
        try {
            future = CompletableFuture.supplyAsync(task, world);
        } catch (SkipSentryException e) {
            throw new AssertionError("World '" + world.getName() + "' is no longer accepting tasks,"
                + " so a read can never be drained.", e);
        }
        if (!tryAwaitUntil(future::isDone, timeout)) {
            // The queued task is left behind deliberately: CompletableFuture's AsyncSupply skips a
            // completed future's supplier, so the residue is one inert object on an unbounded queue.
            throw new AssertionError("World read was not drained within " + timeout
                + " — is the world frozen with no pending steps?");
        }
        return future.join();
    }

    /**
     * Places a block, on the world thread.
     *
     * <p>Drives the world until the write lands, so this is a way of changing the world rather than
     * a way of reading it — an assertion must not reach for it.
     *
     * @param x the block x
     * @param y the block y
     * @param z the block z
     * @param blockId the block type's asset name
     * @return this world
     */
    public TestWorld setBlock(int x, int y, int z, String blockId) {
        return run(() -> world.setBlock(x, y, z, blockId));
    }

    /**
     * Loads the chunk containing {@code (blockX, *, blockZ)} and keeps it ticking, so per-tick
     * block systems run for it. A player-less server does not keep arbitrary chunks ticking,
     * and its unloading system would otherwise clear the ticking flag.
     */
    public WorldChunk loadChunkTicking(int blockX, int blockZ) {
        run(() -> world.getWorldConfig().setCanUnloadChunks(false));

        CompletableFuture<WorldChunk> future =
            world.getChunkAsync(ChunkUtil.indexChunkFromBlock(blockX, blockZ));
        // Generation happens on worldgen threads but its completion callback runs on the world
        // thread, so real-time waiting has to be interleaved with stepping.
        long deadline = System.nanoTime() + 60_000_000_000L;
        while (!future.isDone()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Chunk at block (" + blockX + "," + blockZ
                    + ") did not load within 60s");
            }
            step(40);
            sleepQuietly(20);
        }
        return future.join();
    }

    /**
     * The live block-entity component at {@code (x, y, z)}, or null if there is none.
     *
     * <p>Must be called on the world thread — from inside {@link #run} or {@link #call}. The
     * returned component is the store's own instance, so mutating it affects the world.
     */
    public <T extends Component<ChunkStore>> T blockComponent(int x, int y, int z,
                                                              ComponentType<ChunkStore, T> type) {
        Ref<ChunkStore> blockRef = blockRef(x, y, z);
        return blockRef == null ? null : world.getChunkStore().getStore().getComponent(blockRef, type);
    }

    /** Whether a block entity exists at {@code (x, y, z)}. Call on the world thread. */
    public boolean hasBlockEntity(int x, int y, int z) {
        return blockRef(x, y, z) != null;
    }

    private Ref<ChunkStore> blockRef(int x, int y, int z) {
        ChunkStore chunkStore = world.getChunkStore();
        Ref<ChunkStore> chunkRef = chunkStore.getChunkReference(ChunkUtil.indexChunkFromBlock(x, z));
        if (chunkRef == null || !chunkRef.isValid()) {
            return null;
        }
        BlockComponentChunk blocks =
            chunkStore.getStore().getComponent(chunkRef, BlockComponentChunk.getComponentType());
        return blocks == null ? null : blocks.getEntityReference(ChunkUtil.indexBlockInColumn(x, y, z));
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while waiting on the world", e);
        }
    }
}
