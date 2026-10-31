package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorActivateButton;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorCreateAsset;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorCreateAssetPack;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorCreateDirectory;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorDeleteAsset;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorDeleteAssetPack;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorDeleteDirectory;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorDiscardChanges;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorExportAssets;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorFetchAsset;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorFetchAutoCompleteData;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorFetchJsonAssetWithParents;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorFetchLastModifiedAssets;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorInitialize;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorRedoChanges;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorRenameAsset;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorRenameDirectory;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorRequestAssetInheritance;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorRequestChildrenList;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorRequestDataset;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorSelectAsset;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorSetGameTime;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorSubscribeModifiedAssetsChanges;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorUndoChanges;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorUpdateAsset;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorUpdateAssetPackManifest;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorUpdateJsonAsset;
import com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorUpdateWeatherPreviewLock;
import com.hypixel.hytale.protocol.packets.asseteditor.FailureReply;
import com.hypixel.hytale.protocol.packets.asseteditor.SuccessReply;
import lombok.RequiredArgsConstructor;
import net.haro0.hytale.hyunit.testkit.Sends;
import net.haro0.hytale.hyunit.testkit.Uncalibrated;

/**
 * The 30 asset editor packets this build's server accepts, one typed send each.
 *
 * <p>Reached from {@code TestPlayer.assetEditor()}.
 *
 * <p>Generated from {@code PacketRegistry} and never hand-edited: a guard test compares this
 * file to what the generator emits, so an edit here fails the build. Adding a modelled action
 * means teaching the generator to emit this class as an abstract {@code BotAssetEditorSends}
 * and hand-writing a {@code BotAssetEditor} subclass, which regeneration then leaves alone.
 *
 * <p>Regeneration is manual, so a Hytale update that adds, removes or renames a asset editor
 * packet arrives as a reviewable diff rather than as a silently different published API.
 *
 * <p>Every method names a packet <em>type</em> and never a field. When Hytale renames or drops
 * a field, the caller's own packet construction stops compiling, which is where that breakage
 * belongs; the testkit does not quietly keep sending something else.
 */
@Uncalibrated(area = "asset-editor")
@RequiredArgsConstructor
public final class BotAssetEditor {

    private final TestPlayer player;

    /**
     * Sends {@code AssetEditorActivateButton} (to-server id 335) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorActivateButton}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorActivateButton.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer activateButton(AssetEditorActivateButton packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorCreateAsset} (to-server id 327) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorCreateAsset}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorCreateAsset.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer createAsset(AssetEditorCreateAsset packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorCreateAssetPack} (to-server id 316) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorCreateAssetPack}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorCreateAssetPack.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer createAssetPack(AssetEditorCreateAssetPack packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorCreateDirectory} (to-server id 307) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorCreateDirectory}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorCreateDirectory.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer createDirectory(AssetEditorCreateDirectory packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorDeleteAsset} (to-server id 329) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorDeleteAsset}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorDeleteAsset.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer deleteAsset(AssetEditorDeleteAsset packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorDeleteAssetPack} (to-server id 317) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorDeleteAssetPack}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorDeleteAssetPack.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer deleteAssetPack(AssetEditorDeleteAssetPack packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorDeleteDirectory} (to-server id 308) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorDeleteDirectory}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorDeleteDirectory.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer deleteDirectory(AssetEditorDeleteDirectory packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorDiscardChanges} (to-server id 330) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorDiscardChanges}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorDiscardChanges.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer discardChanges(AssetEditorDiscardChanges packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorExportAssets} (to-server id 342) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorExportAssets}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorExportAssets.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer exportAssets(AssetEditorExportAssets packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorFetchAsset} (to-server id 310) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorFetchAsset}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorFetchAsset.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer fetchAsset(AssetEditorFetchAsset packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorFetchAutoCompleteData} (to-server id 331) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorFetchAutoCompleteData}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorFetchAutoCompleteData.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer fetchAutoCompleteData(
            AssetEditorFetchAutoCompleteData packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorFetchJsonAssetWithParents} (to-server id 311) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorFetchJsonAssetWithParents}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorFetchJsonAssetWithParents.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer fetchJsonAssetWithParents(
            AssetEditorFetchJsonAssetWithParents packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorFetchLastModifiedAssets} (to-server id 338) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorFetchLastModifiedAssets}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorFetchLastModifiedAssets.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer fetchLastModifiedAssets(
            AssetEditorFetchLastModifiedAssets packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorInitialize} (to-server id 302) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorInitialize}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorInitialize.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer initialize(AssetEditorInitialize packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorRedoChanges} (to-server id 350) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorRedoChanges}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorRedoChanges.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer redoChanges(AssetEditorRedoChanges packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorRenameAsset} (to-server id 328) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorRenameAsset}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorRenameAsset.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer renameAsset(AssetEditorRenameAsset packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorRenameDirectory} (to-server id 309) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorRenameDirectory}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorRenameDirectory.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer renameDirectory(AssetEditorRenameDirectory packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorRequestAssetInheritance} (to-server id 357) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorRequestAssetInheritance}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorRequestAssetInheritance.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer requestAssetInheritance(
            AssetEditorRequestAssetInheritance packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorRequestChildrenList} (to-server id 321) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorRequestChildrenList}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorRequestChildrenList.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer requestChildrenList(AssetEditorRequestChildrenList packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorRequestDataset} (to-server id 333) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorRequestDataset}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorRequestDataset.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer requestDataset(AssetEditorRequestDataset packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorSelectAsset} (to-server id 336) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorSelectAsset}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorSelectAsset.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer selectAsset(AssetEditorSelectAsset packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorSetGameTime} (to-server id 352) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorSetGameTime}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorSetGameTime.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer setGameTime(AssetEditorSetGameTime packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorSubscribeModifiedAssetsChanges} (to-server id 341) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorSubscribeModifiedAssetsChanges}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorSubscribeModifiedAssetsChanges.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer subscribeModifiedAssetsChanges(
            AssetEditorSubscribeModifiedAssetsChanges packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorUndoChanges} (to-server id 349) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorUndoChanges}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorUndoChanges.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer undoChanges(AssetEditorUndoChanges packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorUpdateAsset} (to-server id 324) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorUpdateAsset}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorUpdateAsset.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer updateAsset(AssetEditorUpdateAsset packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorUpdateAssetPackManifest} (to-server id 359) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorUpdateAssetPackManifest}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorUpdateAssetPackManifest.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer updateAssetPackManifest(
            AssetEditorUpdateAssetPackManifest packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorUpdateJsonAsset} (to-server id 323) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorUpdateJsonAsset}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorUpdateJsonAsset.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer updateJsonAsset(AssetEditorUpdateJsonAsset packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code AssetEditorUpdateWeatherPreviewLock} (to-server id 354) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code AssetEditorUpdateWeatherPreviewLock}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(AssetEditorUpdateWeatherPreviewLock.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer updateWeatherPreviewLock(
            AssetEditorUpdateWeatherPreviewLock packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code FailureReply} (to-server id 300) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code FailureReply}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(FailureReply.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer failureReply(FailureReply packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code SuccessReply} (to-server id 301) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the asset editor actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code SuccessReply}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(SuccessReply.class)
    @Uncalibrated(area = "asset-editor")
    public TestPlayer successReply(SuccessReply packet) throws Exception {
        return send(packet);
    }

    private TestPlayer send(Packet packet) throws Exception {
        player.send(packet);
        return player;
    }
}
