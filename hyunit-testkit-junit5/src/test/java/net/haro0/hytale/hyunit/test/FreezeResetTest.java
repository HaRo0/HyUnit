package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves a freeze cannot outlive the test that took it.
 *
 * <p>One server is shared by every test in the JVM, so a frozen world is shared too. A test that
 * froze and then failed used to leave every later test running against a world nothing advances,
 * and those tests failed for reasons unrelated to what they assert — which is why two tests in this
 * suite used to open with a defensive {@code world.resume()}. Those calls are gone; this is what
 * replaced them.
 *
 * <p>Ordered, because the whole assertion is that the second test does not inherit what the first
 * one left. Written as two tests rather than one because a single test cannot observe its own
 * teardown.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FreezeResetTest extends HytaleServerTest {

    @Test
    @Order(1)
    void aTestMayLeaveTheWorldFrozen(TestWorld world) {
        world.freeze();
        assertTrue(world.isFrozen(), "the world should be frozen for the rest of this test");
        // Deliberately no resume: this is the failure mode being guarded against.
    }

    @Test
    @Order(2)
    void theNextTestGetsARunningWorld(TestWorld world) {
        assertFalse(world.isFrozen(),
            "the previous test left the world frozen and nothing reset it, so every later test"
                + " would run against a world that never advances");
    }
}
