package net.haro0.hytale.hyunit.testkit.assertions;

import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;

/**
 * The entry point for asserting on what the server holds.
 *
 * <p>Static-import it and start every assertion with the subject:
 *
 * <pre>{@code
 * import static net.haro0.hytale.hyunit.testkit.assertions.HyUnitAssertions.*;
 *
 * assertOnServer(world).block(10, 64, 10).is("Stone");
 * assertOnServer(world).stepping(20).entity().withComponent(NPCEntity.getComponentType()).count(3);
 * assertOnServer(player).stepping(20).position().is(10, 64, 10, 0.5);
 * assertOnBot(player).message(text -> text.contains("mymod.hello"));
 * }</pre>
 *
 * <p>Failures are plain {@link AssertionError}s, so this works under any runner and adds no
 * test-framework dependency to {@code hyunit-testkit}. Their messages name blocks and items the
 * way a test wrote them, never as the numeric ids the engine stores.
 *
 * <p>Server truth, not bot belief: what a simulated player sent is a request the server may
 * decline, and {@code assertOnServer} reads what it actually did with it. {@code assertOnBot} is
 * the other side, for when the traffic itself is the behaviour under test.
 */
public final class HyUnitAssertions {

    private HyUnitAssertions() {
    }

    /**
     * Begins an assertion about a world.
     *
     * @param world the world to read
     * @return the assertion's configuration and subject selectors
     */
    public static WorldAssert assertOnServer(TestWorld world) {
        return new WorldAssert(world);
    }

    /**
     * Begins an assertion about what the server holds for a player.
     *
     * @param player the player to read the server's record of
     * @return the assertion's configuration and subject selectors
     */
    public static PlayerAssert assertOnServer(TestPlayer player) {
        return new PlayerAssert(player);
    }

    /**
     * Begins an assertion about what a player received.
     *
     * @param player the player whose inbound traffic to read
     * @return the assertion's configuration and subject selectors
     */
    public static BotAssert assertOnBot(TestPlayer player) {
        return new BotAssert(player);
    }
}
