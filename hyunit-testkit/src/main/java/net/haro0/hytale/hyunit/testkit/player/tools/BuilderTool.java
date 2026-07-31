package net.haro0.hytale.hyunit.testkit.player.tools;

import net.haro0.hytale.hyunit.testkit.Uncalibrated;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;

/**
 * The builder tools' to-server surface, reached from {@code TestPlayer.builderTools()}.
 *
 * <p>The typed sends live on {@link BuilderToolSends}, which is regenerated wholesale whenever
 * Hytale's packet set moves. This class is the half a human owns, and the reason the split exists:
 * anything hand-written survives regeneration because the generator never writes here.
 *
 * <p>That is where a builder-tool action modelled in ordinary types — block coordinates and a
 * brush shape rather than a populated packet — will land, once a recording of the real tools says
 * what such a method would have to send. Until then the type is {@code @Uncalibrated} and there is
 * nothing to add: inventing a parameter list for traffic nobody has observed is exactly the failure
 * the annotation exists to flag.
 */
@Uncalibrated(area = "builder-tools")
public final class BuilderTool extends BuilderToolSends {

    /**
     * Binds the builder tools' sends to a player.
     *
     * @param player the player the packets are sent as
     */
    public BuilderTool(TestPlayer player) {
        super(player);
    }
}
