package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.builtin.crafting.component.BenchBlock;
import com.hypixel.hytale.builtin.crafting.component.ProcessingBenchBlock;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockComponentChunk;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import lombok.SneakyThrows;
import net.haro0.hytale.hyunit.world.WorldWrapper;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end tests against the in-process, transformed Hytale server: deterministic
 * manual ticking, and smelting cobalt in a furnace block.
 */
class WorldTickTest extends HytaleServerTest {

    @Test
    void manualSteppingAdvancesWorldTickByExactAmount() {
        World world = HytaleServerHarness.defaultWorld();
        assertNotNull(world, "default world should exist after boot");

        WorldTicker ticker = HytaleServerHarness.ticker(world);

        // Stop the engine from advancing the world on its own. The control fields are not
        // volatile, so wait until the tick counter actually stabilizes before capturing the
        // baseline, otherwise a few base ticks could still slip in and skew the count.
        ticker.stopBaseTicks();
        long before = HytaleServerHarness.awaitStableTick(world, 300, 5_000);

        // Request exactly 100 manual ticks; they are drained on the world's own TickingThread.
        ticker.stepTicks(100);
        HytaleServerHarness.awaitUntil(() -> world.getTick() >= before + 100, 5_000);

        // After draining, manual mode persists (keepManual), so the count settles at +100.
        long after = HytaleServerHarness.awaitStableTick(world, 300, 5_000);
        assertEquals(before + 100, after, "world should have advanced exactly 100 ticks");
    }

    @Test
    @SneakyThrows
    void smeltingCobaltInFurnace() {
        final int x = 0, y = 180, z = 0;
        World world = HytaleServerHarness.defaultWorld();
        assertNotNull(world, "default world should exist after boot");

        WorldTicker ticker = new WorldWrapper(world).getTicker();

        // The chunk holding the furnace must be loaded AND ticking, otherwise the
        // per-tick furnace processing system never runs for it.
        HytaleServerHarness.loadChunkTicking(world, ticker, x, z);

        // Place the furnace, then step so the bench lifecycle system adds the
        // ProcessingBenchBlock component and runs setupSlots (creates the containers).
        HytaleServerHarness.runOnWorld(world, ticker, () -> world.setBlock(x, y, z, "Bench_Furnace"));
        HytaleServerHarness.stepTicks(world, ticker, 5);

        // Load fuel + input and activate the furnace, operating on the LIVE block component
        // (the store reference) rather than a detached holder copy.
        HytaleServerHarness.runOnWorld(world, ticker, () -> {
            Ref<ChunkStore> blockRef = liveBlockRef(world, x, y, z);
            assertNotNull(blockRef, "furnace block entity should exist after placement");
            Store<ChunkStore> store = world.getChunkStore().getStore();
            ProcessingBenchBlock furnace = store.getComponent(blockRef, ProcessingBenchBlock.getComponentType());
            BenchBlock benchBlock = store.getComponent(blockRef, BenchBlock.getComponentType());
            assertNotNull(furnace, "ProcessingBenchBlock component should exist");
            assertNotNull(benchBlock, "BenchBlock component should exist");

            furnace.getFuelContainer().addItemStack(new ItemStack("Ingredient_Charcoal", 64));
            furnace.getInputContainer().addItemStack(new ItemStack("Ore_Cobalt", 25));
            furnace.setActive(true, benchBlock, null);
        });
        HytaleServerHarness.stepTicks(world, ticker, 5);

        // Smelting advances by game time, so the tick count is not fixed: drive ticks and
        // poll the live output container until the cobalt bars appear.
        var output = new AtomicReference<ItemStack>();
        int maxTicks = 300_000;
        int batch = 500;
        for (int stepped = 0; stepped < maxTicks; stepped += batch) {
            HytaleServerHarness.stepTicks(world, ticker, batch);
            ItemStack out = HytaleServerHarness.callOnWorld(world, ticker, () -> {
                Ref<ChunkStore> blockRef = liveBlockRef(world, x, y, z);
                if (blockRef == null) {
                    return null;
                }
                Store<ChunkStore> store = world.getChunkStore().getStore();
                ProcessingBenchBlock furnace = store.getComponent(blockRef, ProcessingBenchBlock.getComponentType());
                BenchBlock benchBlock = store.getComponent(blockRef, BenchBlock.getComponentType());
                if (furnace == null) {
                    return null;
                }
                // One charcoal stack isn't enough fuel for 25 ore, so keep the furnace
                // topped up and lit until all the ore has been smelted.
                ItemStack fuel = furnace.getFuelContainer().getItemStack((short) 0);
                if (fuel == null || fuel.getQuantity() < 16) {
                    furnace.getFuelContainer().addItemStack(new ItemStack("Ingredient_Charcoal", 64));
                }
                if (!furnace.isActive() && benchBlock != null
                        && furnace.getInputContainer().getItemStack((short) 0) != null) {
                    furnace.setActive(true, benchBlock, null);
                }
                return furnace.getOutputContainer().getItemStack((short) 0);
            });
            output.set(out);
            if (out != null && "Ingredient_Bar_Cobalt".equals(out.getItemId()) && out.getQuantity() >= 25) {
                break;
            }
        }

        ItemStack stack = output.get();
        assertNotNull(stack, "furnace output slot 0 should contain smelted bars");
        assertEquals("Ingredient_Bar_Cobalt", stack.getItemId());
        // 25 ore yields at least 25 bars (the furnace also produces bonus bars from
        // charcoal's ExtraOutput mechanic, so the total is >= 25).
        assertTrue(stack.getQuantity() >= 25, "expected at least 25 cobalt bars, got " + stack.getQuantity());
    }

    /**
     * Resolves the live block-entity {@link Ref} for the block at {@code (x,y,z)} via the
     * chunk store (the same path interactions use), so component mutations persist. Must be
     * called on the world thread.
     */
    private static Ref<ChunkStore> liveBlockRef(World world, int x, int y, int z) {
        ChunkStore chunkStore = world.getChunkStore();
        Ref<ChunkStore> chunkRef = chunkStore.getChunkReference(ChunkUtil.indexChunkFromBlock(x, z));
        if (chunkRef == null || !chunkRef.isValid()) {
            return null;
        }
        BlockComponentChunk blockComponentChunk =
            chunkStore.getStore().getComponent(chunkRef, BlockComponentChunk.getComponentType());
        if (blockComponentChunk == null) {
            return null;
        }
        return blockComponentChunk.getEntityReference(ChunkUtil.indexBlockInColumn(x, y, z));
    }
}
