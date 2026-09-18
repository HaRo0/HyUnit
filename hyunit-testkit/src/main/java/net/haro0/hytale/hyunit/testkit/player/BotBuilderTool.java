package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolArgUpdate;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolColorAction;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolEntityAction;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolExtrudeAction;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolGMaskPresetLoadResponse;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolGeneralAction;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolLineAction;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolOnUseInteraction;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolPasteClipboard;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolRandomizeClipboard;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolResetClipboardRotation;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolRotateClipboard;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolSelectionToolAskForClipboard;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolSelectionTransform;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolSelectionUpdate;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolSetEntityCollision;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolSetEntityLight;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolSetEntityPickupEnabled;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolSetEntityScale;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolSetEntityTransform;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolSetEntityType;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolSetNPCDebug;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolSetTransformationModeState;
import com.hypixel.hytale.protocol.packets.buildertools.BuilderToolStackArea;
import com.hypixel.hytale.protocol.packets.buildertools.PrefabSetAnchor;
import com.hypixel.hytale.protocol.packets.buildertools.PrefabUnselectPrefab;
import lombok.RequiredArgsConstructor;
import net.haro0.hytale.hyunit.testkit.Sends;
import net.haro0.hytale.hyunit.testkit.Uncalibrated;

/**
 * The 26 builder tools packets this build's server accepts, one typed send each.
 *
 * <p>Reached from {@code TestPlayer.builderTools()}.
 *
 * <p>Generated from {@code PacketRegistry} and never hand-edited: a guard test compares this
 * file to what the generator emits, so an edit here fails the build. Adding a modelled action
 * means teaching the generator to emit this class as an abstract {@code BotBuilderToolSends}
 * and hand-writing a {@code BotBuilderTool} subclass, which regeneration then leaves alone.
 *
 * <p>Regeneration is manual, so a Hytale update that adds, removes or renames a builder tools
 * packet arrives as a reviewable diff rather than as a silently different published API.
 *
 * <p>Every method names a packet <em>type</em> and never a field. When Hytale renames or drops
 * a field, the caller's own packet construction stops compiling, which is where that breakage
 * belongs; the testkit does not quietly keep sending something else.
 */
@Uncalibrated(area = "builder-tools")
@RequiredArgsConstructor
public final class BotBuilderTool {

    private final TestPlayer player;

    /**
     * Sends {@code BuilderToolArgUpdate} (to-server id 400) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolArgUpdate}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolArgUpdate.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer argUpdate(BuilderToolArgUpdate packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolColorAction} (to-server id 433) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolColorAction}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolColorAction.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer colorAction(BuilderToolColorAction packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolEntityAction} (to-server id 401) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolEntityAction}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolEntityAction.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer entityAction(BuilderToolEntityAction packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolExtrudeAction} (to-server id 403) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolExtrudeAction}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolExtrudeAction.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer extrudeAction(BuilderToolExtrudeAction packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolGMaskPresetLoadResponse} (to-server id 431) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolGMaskPresetLoadResponse}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolGMaskPresetLoadResponse.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer gMaskPresetLoadResponse(
            BuilderToolGMaskPresetLoadResponse packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolGeneralAction} (to-server id 412) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolGeneralAction}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolGeneralAction.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer generalAction(BuilderToolGeneralAction packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolLineAction} (to-server id 414) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolLineAction}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolLineAction.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer lineAction(BuilderToolLineAction packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolOnUseInteraction} (to-server id 413) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolOnUseInteraction}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolOnUseInteraction.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer onUseInteraction(BuilderToolOnUseInteraction packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolPasteClipboard} (to-server id 407) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolPasteClipboard}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolPasteClipboard.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer pasteClipboard(BuilderToolPasteClipboard packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolRandomizeClipboard} (to-server id 428) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolRandomizeClipboard}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolRandomizeClipboard.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer randomizeClipboard(BuilderToolRandomizeClipboard packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolResetClipboardRotation} (to-server id 427) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolResetClipboardRotation}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolResetClipboardRotation.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer resetClipboardRotation(
            BuilderToolResetClipboardRotation packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolRotateClipboard} (to-server id 406) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolRotateClipboard}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolRotateClipboard.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer rotateClipboard(BuilderToolRotateClipboard packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolSelectionToolAskForClipboard} (to-server id 410) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolSelectionToolAskForClipboard}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolSelectionToolAskForClipboard.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer selectionToolAskForClipboard(
            BuilderToolSelectionToolAskForClipboard packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolSelectionTransform} (to-server id 405) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolSelectionTransform}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolSelectionTransform.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer selectionTransform(BuilderToolSelectionTransform packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolSelectionUpdate} (to-server id 409) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolSelectionUpdate}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolSelectionUpdate.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer selectionUpdate(BuilderToolSelectionUpdate packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolSetEntityCollision} (to-server id 425) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolSetEntityCollision}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolSetEntityCollision.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer setEntityCollision(BuilderToolSetEntityCollision packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolSetEntityLight} (to-server id 422) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolSetEntityLight}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolSetEntityLight.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer setEntityLight(BuilderToolSetEntityLight packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolSetEntityPickupEnabled} (to-server id 421) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolSetEntityPickupEnabled}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolSetEntityPickupEnabled.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer setEntityPickupEnabled(
            BuilderToolSetEntityPickupEnabled packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolSetEntityScale} (to-server id 420) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolSetEntityScale}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolSetEntityScale.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer setEntityScale(BuilderToolSetEntityScale packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolSetEntityTransform} (to-server id 402) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolSetEntityTransform}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolSetEntityTransform.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer setEntityTransform(BuilderToolSetEntityTransform packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolSetEntityType} (to-server id 424) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolSetEntityType}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolSetEntityType.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer setEntityType(BuilderToolSetEntityType packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolSetNPCDebug} (to-server id 423) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolSetNPCDebug}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolSetNPCDebug.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer setNPCDebug(BuilderToolSetNPCDebug packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolSetTransformationModeState} (to-server id 408) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolSetTransformationModeState}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolSetTransformationModeState.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer setTransformationModeState(
            BuilderToolSetTransformationModeState packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code BuilderToolStackArea} (to-server id 404) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code BuilderToolStackArea}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(BuilderToolStackArea.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer stackArea(BuilderToolStackArea packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code PrefabSetAnchor} (to-server id 426) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code PrefabSetAnchor}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(PrefabSetAnchor.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer prefabSetAnchor(PrefabSetAnchor packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code PrefabUnselectPrefab} (to-server id 417) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the builder tools actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code PrefabUnselectPrefab}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(PrefabUnselectPrefab.class)
    @Uncalibrated(area = "builder-tools")
    public TestPlayer prefabUnselectPrefab(PrefabUnselectPrefab packet) throws Exception {
        return send(packet);
    }

    private TestPlayer send(Packet packet) throws Exception {
        player.send(packet);
        return player;
    }
}
