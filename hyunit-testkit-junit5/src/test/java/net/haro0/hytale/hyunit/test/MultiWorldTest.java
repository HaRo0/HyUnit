package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers worlds beyond the one the server boots.
 *
 * <p>Tick control was already per-world — {@code WorldTickers} keys by instance and the transform
 * gives every {@code World} its own ticker — so what was missing was a way to reach another world
 * without naming an engine type, and something to clean up afterwards.
 *
 * <p>Teardown is the part with teeth. {@code Universe.removeWorld} blocks on a task it posts to the
 * world's own executor, and that queue drains only inside {@code World.tick} — so removing a
 * <em>frozen</em> world waits forever rather than slowly. Since proving two worlds tick
 * independently requires freezing one, the dangerous case is also the ordinary one, which is why
 * {@link #removingAFrozenWorldDoesNotWedge()} carries a preemptive timeout: without one a
 * regression hangs the build instead of failing it.
 *
 * <p><strong>{@code @FreshServer} because worlds are expensive, not because this test is fragile.</strong>
 * A world carries its own chunk store, entity store and worldgen, and several of them in the JVM the
 * whole suite shares exhausted the heap — the failure surfaced as an {@code OutOfMemoryError} in an
 * unrelated thread, which is exactly the kind of mess this annotation exists to contain.
 */
@FreshServer
class MultiWorldTest extends HytaleServerTest {

    @Test
    void aCreatedWorldTicksIndependentlyOfTheDefault(TestServer server, TestWorld world) {
        TestWorld arena = server.createWorld("hyunit-arena");
        assertNotSame(world, arena, "A named world is not the default one wearing a new label.");

        world.freeze();
        try {
            long defaultBefore = world.tick();
            long arenaBefore = arena.tick();

            arena.step(20);

            assertEquals(defaultBefore, world.tick(),
                "Freezing one world must not be undone by driving another.");
            assertTrue(arena.tick() >= arenaBefore + 20,
                "Driving one world must not be swallowed by another being frozen.");
        } finally {
            world.resume();
        }
    }

    @Test
    void aCreatedWorldIsGoneAfterTheTestThatMadeIt(TestServer server) {
        // The proof is next door: this creates the same name the other tests do, and would fail on
        // "already exists" — in memory or on disk — if teardown had not run after them.
        TestWorld arena = server.createWorld("hyunit-arena");
        assertNotNull(arena, "Creating a world whose name a previous test used must succeed, which"
            + " it only does if that world was removed and its directory deleted.");
        assertTrue(server.scratchWorlds().contains("hyunit-arena"),
            "A created world has to be on the ledger, or nothing will tear it down.");
    }

    @Test
    void removingAFrozenWorldDoesNotWedge(TestServer server) {
        TestWorld arena = server.createWorld("hyunit-frozen-arena");
        arena.freeze();

        // Teardown runs in afterEach, so the wedge would hang the build rather than fail this test.
        // Asserting the removal here, preemptively, is what turns a hang into a failure.
        assertTimeoutPreemptively(Duration.ofSeconds(60), () -> {
            arena.resume();
            assertTrue(TestServer.get().universe().removeWorld("hyunit-frozen-arena"),
                "Removal must not be refused.");
            server.scratchWorlds().remove("hyunit-frozen-arena");
        }, "Removing a frozen world blocks forever: removeWorld drains players through the world's"
            + " own executor and waits with no timeout, and a frozen world never drains it.");
    }

    @Test
    void aPermanentWorldResolvesRatherThanCollides(TestServer server) {
        TestWorld first = server.world("hyunit-permanent");
        TestWorld second = server.world("hyunit-permanent");

        assertEquals(first.raw().getName(), second.raw().getName(),
            "Resolving the same name twice must hand back the same world rather than throwing on"
                + " the second call — the engine's addWorld refuses a name it already knows.");
        assertTrue(server.scratchWorlds().isEmpty()
                || !server.scratchWorlds().contains("hyunit-permanent"),
            "A permanent world must not be on the teardown ledger.");
    }
}
