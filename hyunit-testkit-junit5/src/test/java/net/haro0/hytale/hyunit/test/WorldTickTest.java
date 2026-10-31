package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.builtin.crafting.component.BenchBlock;
import com.hypixel.hytale.builtin.crafting.component.ProcessingBenchBlock;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** End-to-end tests against the in-process, transformed Hytale server. */
class WorldTickTest extends HytaleServerTest {

    private static final Duration STABLE = Duration.ofMillis(300);
    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    @Test
    void manualSteppingAdvancesWorldTickByExactAmount(TestWorld world) {
        try {
            world.freeze();
            long before = world.awaitStableTick(STABLE, TIMEOUT);

            world.step(100);

            assertEquals(before + 100, world.awaitStableTick(STABLE, TIMEOUT),
                "world should have advanced exactly 100 ticks");
        } finally {
            world.resume();
        }
    }

    @Test
    void smeltingCobaltInFurnace(TestWorld world) {
        final int x = 2, y = 180, z = 2;
        world.loadChunkTicking(x, z);
        // An unsupported furnace is broken by block physics part-way through smelting, so it
        // stands on stone. The platform stays inside chunk (0, 0), the only one loaded.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                world.setBlock(x + dx, y - 1, z + dz, "Rock_Stone");
            }
        }
        world.setBlock(x, y, z, "Bench_Furnace");
        world.step(5);

        world.run(() -> {
            ProcessingBenchBlock furnace = world.blockComponent(x, y, z, ProcessingBenchBlock.getComponentType());
            BenchBlock bench = world.blockComponent(x, y, z, BenchBlock.getComponentType());
            assertNotNull(furnace, "furnace block entity should exist after placement");
            furnace.getFuelContainer().addItemStack(new ItemStack("Ingredient_Charcoal", 64));
            furnace.getInputContainer().addItemStack(new ItemStack("Ore_Cobalt", 25));
            furnace.setActive(true, bench, null);
        });

        // callDrivingTheWorld, not call: this predicate runs inside a loop that is deliberately
        // driving the world faster than real time, and smelting needs far more ticks than 30 TPS
        // would deliver in a test's patience. A waiting read here rate-limits the whole loop to
        // wall clock — measured at 44s for this one test against under 3s driving.
        boolean smelted = world.stepUntil(() -> world.callDrivingTheWorld(() -> {
            ProcessingBenchBlock furnace = world.blockComponent(x, y, z, ProcessingBenchBlock.getComponentType());
            if (furnace == null) {
                return false;
            }
            ItemStack fuel = furnace.getFuelContainer().getItemStack((short) 0);
            if (fuel == null || fuel.getQuantity() < 16) {
                furnace.getFuelContainer().addItemStack(new ItemStack("Ingredient_Charcoal", 64));
            }
            BenchBlock bench = world.blockComponent(x, y, z, BenchBlock.getComponentType());
            if (!furnace.isActive() && bench != null
                    && furnace.getInputContainer().getItemStack((short) 0) != null) {
                furnace.setActive(true, bench, null);
            }
            ItemStack out = furnace.getOutputContainer().getItemStack((short) 0);
            return out != null && "Ingredient_Bar_Cobalt".equals(out.getItemId()) && out.getQuantity() >= 25;
        }), 300_000);

        assertTrue(smelted, "expected at least 25 cobalt bars in the furnace output");
    }
}
