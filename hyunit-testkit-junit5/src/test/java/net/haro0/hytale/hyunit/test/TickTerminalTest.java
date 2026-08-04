package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static net.haro0.hytale.hyunit.testkit.assertions.HyUnitAssertions.assertOnServer;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Covers the tick terminal, which is HyUnit's headline capability and had no assertion-layer
 * spelling until now.
 */
class TickTerminalTest extends HytaleServerTest {

    @Test
    void anExactAdvanceIsWhatItSaysItIs(TestWorld world) {
        world.freeze();
        try {
            long before = world.tick();
            world.step(50);
            assertOnServer(world).advancedBy(before, 50);
        } finally {
            world.resume();
        }
    }

    @Test
    void aWrongCountFailsAndSaysWhatItGot(TestWorld world) {
        world.freeze();
        try {
            long before = world.tick();
            world.step(3);
            assertThrows(AssertionError.class, () -> assertOnServer(world).advancedBy(before, 7),
                "Advancing 3 is not advancing 7, and the terminal exists to say so.");
        } finally {
            world.resume();
        }
    }

    @Test
    void itRunsOnAStoppedWorld(TestWorld world) {
        world.resume();
        world.freeze();
        try {
            long before = world.tick();
            assertOnServer(world).advancedBy(before, 0);
        } finally {
            world.resume();
        }
    }

    @Test
    void waitingForAnExactCountIsRefused(TestWorld world) {
        world.freeze();
        try {
            long before = world.tick();
            assertThrows(IllegalStateException.class,
                () -> assertOnServer(world).within(Duration.ofSeconds(1)).advancedBy(before, 0),
                "A counter the world moves on its own cannot be polled for an exact value: the"
                    + " assertion would pass or miss on where a poll happened to land.");
        } finally {
            world.resume();
        }
    }

    @Test
    void aNegativeCountIsNotANumberOfTicks(TestWorld world) {
        assertThrows(IllegalArgumentException.class,
            () -> assertOnServer(world).advancedBy(world.tick(), -1));
    }
}
