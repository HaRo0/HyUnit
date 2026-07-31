package net.haro0.hytale.hyunit.testkit.player.tools;

import net.haro0.hytale.hyunit.testkit.Uncalibrated;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;

/**
 * The asset editor's to-server surface, reached from {@code TestPlayer.assetEditor()}.
 *
 * <p>The typed sends live on {@link AssetEditorToolSends}, which is regenerated wholesale whenever
 * Hytale's packet set moves. This class is the half a human owns, and the reason the split exists:
 * anything hand-written survives regeneration because the generator never writes here.
 *
 * <p>That is where an asset-editor action modelled in ordinary types — file paths and asset names
 * rather than a populated packet — will land, once a recording of the real editor says what such a
 * method would have to send. Until then the type is {@code @Uncalibrated} and there is nothing to
 * add: inventing a parameter list for traffic nobody has observed is exactly the failure the
 * annotation exists to flag.
 */
@Uncalibrated(area = "asset-editor")
public final class AssetEditorTool extends AssetEditorToolSends {

    /**
     * Binds the asset editor's sends to a player.
     *
     * @param player the player the packets are sent as
     */
    public AssetEditorTool(TestPlayer player) {
        super(player);
    }
}
