package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolCreate;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolDelete;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolDuplicate;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolEquip;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolGroupCreate;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolGroupMove;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolMove;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolMultiMove;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolResize;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolRotate;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolSelect;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolSetActivationDelay;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolSetCancelDelayedOnExit;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolSetColor;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolSetConditionTiming;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolSetCooldown;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolSetKeepLoaded;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolSetName;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolSetTargetTypes;
import com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolUngroup;
import lombok.RequiredArgsConstructor;
import net.haro0.hytale.hyunit.testkit.Sends;
import net.haro0.hytale.hyunit.testkit.Uncalibrated;

/**
 * The 20 trigger volume tool packets this build's server accepts, one typed send each.
 *
 * <p>Reached from {@code TestPlayer.triggerVolumes()}.
 *
 * <p>Generated from {@code PacketRegistry} and never hand-edited: a guard test compares this
 * file to what the generator emits, so an edit here fails the build. Adding a modelled action
 * means teaching the generator to emit this class as an abstract {@code BotTriggerVolumeSends}
 * and hand-writing a {@code BotTriggerVolume} subclass, which regeneration then leaves alone.
 *
 * <p>Regeneration is manual, so a Hytale update that adds, removes or renames a trigger volume tool
 * packet arrives as a reviewable diff rather than as a silently different published API.
 *
 * <p>Every method names a packet <em>type</em> and never a field. When Hytale renames or drops
 * a field, the caller's own packet construction stops compiling, which is where that breakage
 * belongs; the testkit does not quietly keep sending something else.
 */
@Uncalibrated(area = "trigger-volumes")
@RequiredArgsConstructor
public final class BotTriggerVolume {

    private final TestPlayer player;

    /**
     * Sends {@code TriggerVolumeToolCreate} (to-server id 480) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolCreate}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolCreate.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer create(TriggerVolumeToolCreate packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolDelete} (to-server id 483) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolDelete}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolDelete.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer delete(TriggerVolumeToolDelete packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolDuplicate} (to-server id 505) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolDuplicate}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolDuplicate.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer duplicate(TriggerVolumeToolDuplicate packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolEquip} (to-server id 484) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolEquip}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolEquip.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer equip(TriggerVolumeToolEquip packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolGroupCreate} (to-server id 486) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolGroupCreate}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolGroupCreate.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer groupCreate(TriggerVolumeToolGroupCreate packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolGroupMove} (to-server id 489) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolGroupMove}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolGroupMove.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer groupMove(TriggerVolumeToolGroupMove packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolMove} (to-server id 481) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolMove}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolMove.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer move(TriggerVolumeToolMove packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolMultiMove} (to-server id 491) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolMultiMove}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolMultiMove.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer multiMove(TriggerVolumeToolMultiMove packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolResize} (to-server id 482) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolResize}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolResize.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer resize(TriggerVolumeToolResize packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolRotate} (to-server id 524) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolRotate}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolRotate.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer rotate(TriggerVolumeToolRotate packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolSelect} (to-server id 490) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolSelect}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolSelect.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer select(TriggerVolumeToolSelect packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolSetActivationDelay} (to-server id 502) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolSetActivationDelay}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolSetActivationDelay.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer setActivationDelay(
            TriggerVolumeToolSetActivationDelay packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolSetCancelDelayedOnExit} (to-server id 504) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolSetCancelDelayedOnExit}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolSetCancelDelayedOnExit.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer setCancelDelayedOnExit(
            TriggerVolumeToolSetCancelDelayedOnExit packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolSetColor} (to-server id 492) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolSetColor}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolSetColor.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer setColor(TriggerVolumeToolSetColor packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolSetConditionTiming} (to-server id 506) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolSetConditionTiming}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolSetConditionTiming.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer setConditionTiming(
            TriggerVolumeToolSetConditionTiming packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolSetCooldown} (to-server id 501) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolSetCooldown}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolSetCooldown.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer setCooldown(TriggerVolumeToolSetCooldown packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolSetKeepLoaded} (to-server id 500) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolSetKeepLoaded}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolSetKeepLoaded.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer setKeepLoaded(TriggerVolumeToolSetKeepLoaded packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolSetName} (to-server id 526) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolSetName}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolSetName.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer setName(TriggerVolumeToolSetName packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolSetTargetTypes} (to-server id 493) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolSetTargetTypes}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolSetTargetTypes.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer setTargetTypes(TriggerVolumeToolSetTargetTypes packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code TriggerVolumeToolUngroup} (to-server id 488) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the trigger volume tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code TriggerVolumeToolUngroup}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(TriggerVolumeToolUngroup.class)
    @Uncalibrated(area = "trigger-volumes")
    public TestPlayer ungroup(TriggerVolumeToolUngroup packet) throws Exception {
        return send(packet);
    }

    private TestPlayer send(Packet packet) throws Exception {
        player.send(packet);
        return player;
    }
}
