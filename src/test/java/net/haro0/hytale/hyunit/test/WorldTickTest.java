package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.builtin.crafting.component.BenchBlock;
import com.hypixel.hytale.builtin.crafting.component.ProcessingBenchBlock;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.bench.ProcessingBench;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;
import lombok.SneakyThrows;
import net.haro0.hytale.hyunit.world.WorldWrapper;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * End-to-end proof that the server boots in-process, that the WorldTransformer was
 * applied (the {@code worldTicker} field exists), and that manual ticking advances
 * the world deterministically.
 */
class WorldTickTest extends HytaleServerTest {

    @Test
    void manualSteppingAdvancesWorldTickByExactAmount() {
        World world = HytaleServerHarness.defaultWorld();
        assertNotNull(world, "default world should exist after boot");

        WorldTicker ticker = HytaleServerHarness.ticker(world);

        // Stop the engine from advancing the world on its own. The control fields are not
        // volatile, so wait until the tick counter actually stabilizes before capturing the
        // baseline — otherwise a few base ticks could still slip in and skew the count.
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
    void smeltingCobaltInFurnace(){
        World world = HytaleServerHarness.defaultWorld();
        assertNotNull(world, "default world should exist after boot");

        var wrapper = new WorldWrapper(world);
        var ticker = wrapper.getTicker();

        world.execute(
            () -> world.setBlock(0,180,0, "Bench_Furnace")
        );


        //ticker.stopBaseTicks();
        var start = world.getTick();
        ticker.stepTicks(10);
        HytaleServerHarness.awaitUntil(() -> world.getTick() >= start + 10, 5_000);
        world.execute(
            () ->{
                var type = world.getBlockType(0,180,0);
                var holder = world.getBlockComponentHolder(0,180,0);
                ProcessingBenchBlock processingBlock = holder.getComponent(ProcessingBenchBlock.getComponentType());
                processingBlock.initializeBenchConfig(type);
                var bBlock = holder.getComponent(BenchBlock.getComponentType());
                processingBlock.getFuelContainer().addItemStack(new ItemStack("Ingredient_Charcoal",64));
                processingBlock.getInputContainer().addItemStack(new ItemStack("Ore_Cobalt",25));
                processingBlock.setActive(true,bBlock,null);

            }
        );

        long finalStart = world.getTick();
        //ticker.stepTicks(30*60*10);
        HytaleServerHarness.awaitUntil(() -> world.getTick() >= finalStart + 30*60*1, 50*60*1000);
        var ref = new AtomicReference<ProcessingBenchBlock>();
        world.execute(
            () ->{
                var holder = world.getBlockComponentHolder(0,180,0);
                ref.set(holder.getComponent(ProcessingBenchBlock.getComponentType()));
            }
        );
        ticker.stepTicks(1);
        HytaleServerHarness.awaitUntil(()-> ref.get() != null,5_000);

        assertNotNull(ref.get());
        var output = ref.get().getOutputContainer();
        assertNotNull(output);
        var stack = output.getItemStack((short)0);
        assertNotNull(stack);
        assertEquals("Ingredient_Bar_Cobalt", stack.getItemId());
        assertEquals(25,stack.getQuantity());

    }
}
