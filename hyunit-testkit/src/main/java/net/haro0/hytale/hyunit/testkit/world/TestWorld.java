package net.haro0.hytale.hyunit.testkit.world;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockComponentChunk;
import com.hypixel.hytale.server.core.universe.world.chunk.WorldChunk;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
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
     * Like {@link #awaitUntil} but reports the outcome instead of failing, so the caller can assert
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
