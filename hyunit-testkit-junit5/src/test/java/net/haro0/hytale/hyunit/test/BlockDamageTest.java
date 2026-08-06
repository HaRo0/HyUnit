package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import static net.haro0.hytale.hyunit.testkit.assertions.HyUnitAssertions.assertOnBot;
import static net.haro0.hytale.hyunit.testkit.assertions.HyUnitAssertions.assertOnServer;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Covers block damage from both sides: what the chunk holds, and what a bot was told.
 *
 * <p>The two are separate questions and can disagree. Damage lives on the chunk, in a map keyed by
 * absolute block coordinates, and the entry only exists while the block is below full health — so
 * an untouched block has no entry and reads as pristine. The packet is sent only to bots whose
 * chunk tracker holds that chunk, which is why a bot can be right about the world and still have
 * been told nothing.
 *
 * <p><strong>Nothing here damages a block, because nothing in the send surface does.</strong> A
 * {@code breakBlock} send followed by 40 ticks leaves the block at full health — measured, on
 * 2026-08-06. That send carries {@code @Uncalibrated(interaction)}, so the gap between its name and
 * its effect is exactly what a capture is for. A test asserting that it damages the block would be
 * a regression lock on behaviour the server is not exhibiting, which is the mistake
 * {@code SemanticActionsTest}'s invented jump arc already represents. The positive terminals
 * therefore have no server-driven coverage yet and will get it when {@code interaction} is
 * calibrated.
 */
class BlockDamageTest extends HytaleServerTest {

    @Test
    void aFreshlyPlacedBlockIsUndamagedAndNobodyWasTold(TestServer server, TestWorld world)
            throws Exception {
        try (TestPlayer bot = server.join("Placer")) {
            Vector3d at = bot.onServer().position();
            int x = (int) Math.floor(at.x);
            int y = (int) Math.floor(at.y) + 1;
            int z = (int) Math.floor(at.z);

            world.loadChunkTicking(x, z);
            world.setBlock(x, y, z, "Bench_Furnace");
            world.step(5);

            assertOnServer(world).block(x, y, z).isUndamaged();
            assertOnBot(bot).neverReceivedBlockDamage(x, y, z);
        }
    }

    @Test
    void aNegativeToleranceIsRefusedOnBothSides(TestServer server, TestWorld world)
            throws Exception {
        try (TestPlayer bot = server.join("Picky")) {
            assertThrows(IllegalArgumentException.class,
                () -> assertOnServer(world).block(0, 100, 0).healthIs(0.5, -1));
            assertThrows(IllegalArgumentException.class,
                () -> assertOnBot(bot).receivedBlockDamage(0, 100, 0, 0.5, -1));
        }
    }
}
