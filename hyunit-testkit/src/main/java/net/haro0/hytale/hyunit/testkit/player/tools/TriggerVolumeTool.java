package net.haro0.hytale.hyunit.testkit.player.tools;

import net.haro0.hytale.hyunit.testkit.Uncalibrated;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;

/**
 * The trigger volume tool's to-server surface, reached from {@code TestPlayer.triggerVolumes()}.
 *
 * <p>The typed sends live on {@link TriggerVolumeToolSends}, which is regenerated wholesale
 * whenever Hytale's packet set moves. This class is the half a human owns, and the reason the split
 * exists: anything hand-written survives regeneration because the generator never writes here.
 *
 * <p>These packets share a package with ordinary player traffic and are picked out by their
 * {@code TriggerVolumeTool} name prefix, so a renamed packet leaves this facade rather than
 * silently changing meaning. A trigger-volume action modelled in ordinary types — a bounding box
 * and a target list rather than a populated packet — will land here once a recording of the real
 * tool says what such a method would have to send.
 */
@Uncalibrated(area = "trigger-volumes")
public final class TriggerVolumeTool extends TriggerVolumeToolSends {

    /**
     * Binds the trigger volume tool's sends to a player.
     *
     * @param player the player the packets are sent as
     */
    public TriggerVolumeTool(TestPlayer player) {
        super(player);
    }
}
