package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.units.GameMode;
import org.junit.jupiter.api.Test;

import static net.haro0.hytale.hyunit.testkit.assertions.HyUnitAssertions.assertOnServer;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the terminals that read a player's condition rather than their position or their packets.
 *
 * <p>What can be asserted here is limited by what a test can make happen: nothing in the send
 * surface damages a player, changes their game mode or kills them, so these cover the reads against
 * a freshly joined player and the up-front validation that turns a misspelt asset name into a
 * failure that names it. A stat name resolved to {@code NOT_FOUND} would otherwise compare unequal
 * to every value and report that the stat was wrong rather than that it does not exist — the same
 * trap the weather terminals were built around.
 */
class PlayerVitalsTest extends HytaleServerTest {

    @Test
    void aFreshPlayerIsAliveAndAtFullHealth(TestServer server) throws Exception {
        try (TestPlayer bot = server.join("VitalsBot")) {
            assertOnServer(bot).isAlive();
            assertOnServer(bot).stat("Health").isAtLeast(1).isFull();
        }
    }

    @Test
    void aPlayerIsInExactlyOneOfTheTwoGameModes(TestServer server) throws Exception {
        // Which one is the engine's default, not HyUnit's promise, so pinning it here would be a
        // regression lock on something this repo does not own. That exactly one holds is the part
        // that proves the read works.
        try (TestPlayer bot = server.join("ModeBot")) {
            assertTrue(holds(bot, GameMode.ADVENTURE) ^ holds(bot, GameMode.CREATIVE),
                "A player is in exactly one game mode, so exactly one of the two assertions must"
                    + " pass — if neither does the read is broken, and if both do it is not"
                    + " reading anything.");
        }
    }

    @Test
    void aStatNameThisServerDoesNotKnowIsRefusedByName(TestServer server) throws Exception {
        try (TestPlayer bot = server.join("BadStatBot")) {
            IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
                () -> assertOnServer(bot).stat("Healht"));
            assertTrue(refused.getMessage().contains("Healht"),
                "The failure has to name the misspelling, or it reads as the stat being wrong"
                    + " rather than absent. Was: " + refused.getMessage());
        }
    }

    @Test
    void aDamageCauseThisServerDoesNotKnowIsRefusedByName(TestServer server) throws Exception {
        try (TestPlayer bot = server.join("BadCauseBot")) {
            IllegalArgumentException refused = assertThrows(IllegalArgumentException.class,
                () -> assertOnServer(bot).diedOf("Boredom"));
            assertTrue(refused.getMessage().contains("Boredom"),
                "The failure has to name the cause it could not resolve. Was: "
                    + refused.getMessage());
        }
    }

    private static boolean holds(TestPlayer bot, GameMode mode) {
        try {
            assertOnServer(bot).isInGameMode(mode);
            return true;
        } catch (AssertionError notThisOne) {
            return false;
        }
    }
}
