package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.Packet;

/**
 * The 255 packets this build's server can send a client, one token each.
 *
 * <p>Naming a packet is what an inbox assertion is for, and doing it with one of these names
 * no protocol type: {@code assertOnBot(bot).received(ToClient.PING)} needs no import at all.
 * A token carries its packet's class, so a predicate over it still infers — {@code
 * received(ToClient.PING, p -> p.id == 1)} types {@code p} without the caller naming the type.
 *
 * <p>This is a class rather than an enum because an enum constant cannot carry a type argument,
 * and without one a predicate's parameter degrades to {@code Object}.
 *
 * <p>Generated from {@code PacketRegistry} and never hand-edited: a guard test compares this
 * file to what the generator emits, so an edit here fails the build.
 *
 * <p>Regeneration is manual, so a Hytale update that adds, removes or renames a to-client packet
 * arrives as a reviewable diff rather than as a silently different published API.
 *
 * @param <T> the packet this token stands for
 */
public final class ToClient<T extends Packet> {

    /** The {@code AddOrUpdatePointDisplay} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.AddOrUpdatePointDisplay> ADD_OR_UPDATE_POINT_DISPLAY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.AddOrUpdatePointDisplay.class, "AddOrUpdatePointDisplay");

    /** The {@code AddOrUpdateTriggerVolumeDisplay} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.AddOrUpdateTriggerVolumeDisplay> ADD_OR_UPDATE_TRIGGER_VOLUME_DISPLAY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.AddOrUpdateTriggerVolumeDisplay.class, "AddOrUpdateTriggerVolumeDisplay");

    /** The {@code AddToServerPlayerList} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.AddToServerPlayerList> ADD_TO_SERVER_PLAYER_LIST =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.AddToServerPlayerList.class, "AddToServerPlayerList");

    /** The {@code ApplyKnockback} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.entities.ApplyKnockback> APPLY_KNOCKBACK =
        new ToClient<>(com.hypixel.hytale.protocol.packets.entities.ApplyKnockback.class, "ApplyKnockback");

    /** The {@code ArgCacheInvalidation} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.ArgCacheInvalidation> ARG_CACHE_INVALIDATION =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.ArgCacheInvalidation.class, "ArgCacheInvalidation");

    /** The {@code ArgValuesResponse} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.ArgValuesResponse> ARG_VALUES_RESPONSE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.ArgValuesResponse.class, "ArgValuesResponse");

    /** The {@code AssetEditorAssetListSetup} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorAssetListSetup> ASSET_EDITOR_ASSET_LIST_SETUP =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorAssetListSetup.class, "AssetEditorAssetListSetup");

    /** The {@code AssetEditorAssetListUpdate} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorAssetListUpdate> ASSET_EDITOR_ASSET_LIST_UPDATE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorAssetListUpdate.class, "AssetEditorAssetListUpdate");

    /** The {@code AssetEditorAssetPackSetup} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorAssetPackSetup> ASSET_EDITOR_ASSET_PACK_SETUP =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorAssetPackSetup.class, "AssetEditorAssetPackSetup");

    /** The {@code AssetEditorAssetPackUpdated} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorAssetPackUpdated> ASSET_EDITOR_ASSET_PACK_UPDATED =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorAssetPackUpdated.class, "AssetEditorAssetPackUpdated");

    /** The {@code AssetEditorAssetUpdated} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorAssetUpdated> ASSET_EDITOR_ASSET_UPDATED =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorAssetUpdated.class, "AssetEditorAssetUpdated");

    /** The {@code AssetEditorAuthorization} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorAuthorization> ASSET_EDITOR_AUTHORIZATION =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorAuthorization.class, "AssetEditorAuthorization");

    /** The {@code AssetEditorCapabilities} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorCapabilities> ASSET_EDITOR_CAPABILITIES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorCapabilities.class, "AssetEditorCapabilities");

    /** The {@code AssetEditorDeleteAssetPack} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorDeleteAssetPack> ASSET_EDITOR_DELETE_ASSET_PACK =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorDeleteAssetPack.class, "AssetEditorDeleteAssetPack");

    /** The {@code AssetEditorExportAssetFinalize} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorExportAssetFinalize> ASSET_EDITOR_EXPORT_ASSET_FINALIZE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorExportAssetFinalize.class, "AssetEditorExportAssetFinalize");

    /** The {@code AssetEditorExportAssetInitialize} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorExportAssetInitialize> ASSET_EDITOR_EXPORT_ASSET_INITIALIZE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorExportAssetInitialize.class, "AssetEditorExportAssetInitialize");

    /** The {@code AssetEditorExportAssetPart} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorExportAssetPart> ASSET_EDITOR_EXPORT_ASSET_PART =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorExportAssetPart.class, "AssetEditorExportAssetPart");

    /** The {@code AssetEditorExportComplete} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorExportComplete> ASSET_EDITOR_EXPORT_COMPLETE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorExportComplete.class, "AssetEditorExportComplete");

    /** The {@code AssetEditorExportDeleteAssets} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorExportDeleteAssets> ASSET_EDITOR_EXPORT_DELETE_ASSETS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorExportDeleteAssets.class, "AssetEditorExportDeleteAssets");

    /** The {@code AssetEditorFetchAssetReply} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorFetchAssetReply> ASSET_EDITOR_FETCH_ASSET_REPLY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorFetchAssetReply.class, "AssetEditorFetchAssetReply");

    /** The {@code AssetEditorFetchAutoCompleteDataReply} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorFetchAutoCompleteDataReply> ASSET_EDITOR_FETCH_AUTO_COMPLETE_DATA_REPLY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorFetchAutoCompleteDataReply.class, "AssetEditorFetchAutoCompleteDataReply");

    /** The {@code AssetEditorFetchJsonAssetWithParentsReply} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorFetchJsonAssetWithParentsReply> ASSET_EDITOR_FETCH_JSON_ASSET_WITH_PARENTS_REPLY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorFetchJsonAssetWithParentsReply.class, "AssetEditorFetchJsonAssetWithParentsReply");

    /** The {@code AssetEditorJsonAssetUpdated} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorJsonAssetUpdated> ASSET_EDITOR_JSON_ASSET_UPDATED =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorJsonAssetUpdated.class, "AssetEditorJsonAssetUpdated");

    /** The {@code AssetEditorLastModifiedAssets} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorLastModifiedAssets> ASSET_EDITOR_LAST_MODIFIED_ASSETS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorLastModifiedAssets.class, "AssetEditorLastModifiedAssets");

    /** The {@code AssetEditorModifiedAssetsCount} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorModifiedAssetsCount> ASSET_EDITOR_MODIFIED_ASSETS_COUNT =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorModifiedAssetsCount.class, "AssetEditorModifiedAssetsCount");

    /** The {@code AssetEditorModsDirectories} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorModsDirectories> ASSET_EDITOR_MODS_DIRECTORIES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorModsDirectories.class, "AssetEditorModsDirectories");

    /** The {@code AssetEditorPopupNotification} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorPopupNotification> ASSET_EDITOR_POPUP_NOTIFICATION =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorPopupNotification.class, "AssetEditorPopupNotification");

    /** The {@code AssetEditorRequestAssetInheritanceReply} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorRequestAssetInheritanceReply> ASSET_EDITOR_REQUEST_ASSET_INHERITANCE_REPLY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorRequestAssetInheritanceReply.class, "AssetEditorRequestAssetInheritanceReply");

    /** The {@code AssetEditorRequestChildrenListReply} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorRequestChildrenListReply> ASSET_EDITOR_REQUEST_CHILDREN_LIST_REPLY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorRequestChildrenListReply.class, "AssetEditorRequestChildrenListReply");

    /** The {@code AssetEditorRequestDatasetReply} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorRequestDatasetReply> ASSET_EDITOR_REQUEST_DATASET_REPLY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorRequestDatasetReply.class, "AssetEditorRequestDatasetReply");

    /** The {@code AssetEditorSetupAssetTypes} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorSetupAssetTypes> ASSET_EDITOR_SETUP_ASSET_TYPES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorSetupAssetTypes.class, "AssetEditorSetupAssetTypes");

    /** The {@code AssetEditorSetupSchemas} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorSetupSchemas> ASSET_EDITOR_SETUP_SCHEMAS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorSetupSchemas.class, "AssetEditorSetupSchemas");

    /** The {@code AssetEditorUndoRedoReply} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorUndoRedoReply> ASSET_EDITOR_UNDO_REDO_REPLY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorUndoRedoReply.class, "AssetEditorUndoRedoReply");

    /** The {@code AssetEditorUpdateModelPreview} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorUpdateModelPreview> ASSET_EDITOR_UPDATE_MODEL_PREVIEW =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorUpdateModelPreview.class, "AssetEditorUpdateModelPreview");

    /** The {@code AssetEditorUpdateSecondsPerGameDay} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorUpdateSecondsPerGameDay> ASSET_EDITOR_UPDATE_SECONDS_PER_GAME_DAY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.AssetEditorUpdateSecondsPerGameDay.class, "AssetEditorUpdateSecondsPerGameDay");

    /** The {@code AssetFinalize} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.setup.AssetFinalize> ASSET_FINALIZE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.setup.AssetFinalize.class, "AssetFinalize");

    /** The {@code AssetInitialize} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.setup.AssetInitialize> ASSET_INITIALIZE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.setup.AssetInitialize.class, "AssetInitialize");

    /** The {@code AssetPart} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.setup.AssetPart> ASSET_PART =
        new ToClient<>(com.hypixel.hytale.protocol.packets.setup.AssetPart.class, "AssetPart");

    /** The {@code AuthGrant} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.auth.AuthGrant> AUTH_GRANT =
        new ToClient<>(com.hypixel.hytale.protocol.packets.auth.AuthGrant.class, "AuthGrant");

    /** The {@code BuilderToolsEnabledTools} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.buildertools.BuilderToolsEnabledTools> BUILDER_TOOLS_ENABLED_TOOLS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.buildertools.BuilderToolsEnabledTools.class, "BuilderToolsEnabledTools");

    /** The {@code BuilderToolsSetSoundSet} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.buildertools.BuilderToolsSetSoundSet> BUILDER_TOOLS_SET_SOUND_SET =
        new ToClient<>(com.hypixel.hytale.protocol.packets.buildertools.BuilderToolsSetSoundSet.class, "BuilderToolsSetSoundSet");

    /** The {@code BuilderToolEntityTransformSessionEnd} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.buildertools.BuilderToolEntityTransformSessionEnd> BUILDER_TOOL_ENTITY_TRANSFORM_SESSION_END =
        new ToClient<>(com.hypixel.hytale.protocol.packets.buildertools.BuilderToolEntityTransformSessionEnd.class, "BuilderToolEntityTransformSessionEnd");

    /** The {@code BuilderToolGMaskPreset} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.buildertools.BuilderToolGMaskPreset> BUILDER_TOOL_GMASK_PRESET =
        new ToClient<>(com.hypixel.hytale.protocol.packets.buildertools.BuilderToolGMaskPreset.class, "BuilderToolGMaskPreset");

    /** The {@code BuilderToolHideAnchors} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.buildertools.BuilderToolHideAnchors> BUILDER_TOOL_HIDE_ANCHORS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.buildertools.BuilderToolHideAnchors.class, "BuilderToolHideAnchors");

    /** The {@code BuilderToolLaserPointer} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.buildertools.BuilderToolLaserPointer> BUILDER_TOOL_LASER_POINTER =
        new ToClient<>(com.hypixel.hytale.protocol.packets.buildertools.BuilderToolLaserPointer.class, "BuilderToolLaserPointer");

    /** The {@code BuilderToolPrefabPreview} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.buildertools.BuilderToolPrefabPreview> BUILDER_TOOL_PREFAB_PREVIEW =
        new ToClient<>(com.hypixel.hytale.protocol.packets.buildertools.BuilderToolPrefabPreview.class, "BuilderToolPrefabPreview");

    /** The {@code BuilderToolSelectionToolReplyWithClipboard} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.buildertools.BuilderToolSelectionToolReplyWithClipboard> BUILDER_TOOL_SELECTION_TOOL_REPLY_WITH_CLIPBOARD =
        new ToClient<>(com.hypixel.hytale.protocol.packets.buildertools.BuilderToolSelectionToolReplyWithClipboard.class, "BuilderToolSelectionToolReplyWithClipboard");

    /** The {@code BuilderToolShowAnchor} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.buildertools.BuilderToolShowAnchor> BUILDER_TOOL_SHOW_ANCHOR =
        new ToClient<>(com.hypixel.hytale.protocol.packets.buildertools.BuilderToolShowAnchor.class, "BuilderToolShowAnchor");

    /** The {@code CameraSequenceKeyframes} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.camera.CameraSequenceKeyframes> CAMERA_SEQUENCE_KEYFRAMES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.camera.CameraSequenceKeyframes.class, "CameraSequenceKeyframes");

    /** The {@code CameraShakeEffect} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.camera.CameraShakeEffect> CAMERA_SHAKE_EFFECT =
        new ToClient<>(com.hypixel.hytale.protocol.packets.camera.CameraShakeEffect.class, "CameraShakeEffect");

    /** The {@code CancelInteractionChain} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interaction.CancelInteractionChain> CANCEL_INTERACTION_CHAIN =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interaction.CancelInteractionChain.class, "CancelInteractionChain");

    /** The {@code CancelParticleSystems} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.CancelParticleSystems> CANCEL_PARTICLE_SYSTEMS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.CancelParticleSystems.class, "CancelParticleSystems");

    /** The {@code ChangeVelocity} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.entities.ChangeVelocity> CHANGE_VELOCITY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.entities.ChangeVelocity.class, "ChangeVelocity");

    /** The {@code ClearChunks} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.ClearChunks> CLEAR_CHUNKS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.ClearChunks.class, "ClearChunks");

    /** The {@code ClearDebugShapes} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.ClearDebugShapes> CLEAR_DEBUG_SHAPES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.ClearDebugShapes.class, "ClearDebugShapes");

    /** The {@code ClearEditorTimeOverride} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.ClearEditorTimeOverride> CLEAR_EDITOR_TIME_OVERRIDE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.ClearEditorTimeOverride.class, "ClearEditorTimeOverride");

    /** The {@code ClearWorldMap} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.worldmap.ClearWorldMap> CLEAR_WORLD_MAP =
        new ToClient<>(com.hypixel.hytale.protocol.packets.worldmap.ClearWorldMap.class, "ClearWorldMap");

    /** The {@code ClientReferral} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.auth.ClientReferral> CLIENT_REFERRAL =
        new ToClient<>(com.hypixel.hytale.protocol.packets.auth.ClientReferral.class, "ClientReferral");

    /** The {@code ClientTeleport} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.ClientTeleport> CLIENT_TELEPORT =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.ClientTeleport.class, "ClientTeleport");

    /** The {@code CloseWindow} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.window.CloseWindow> CLOSE_WINDOW =
        new ToClient<>(com.hypixel.hytale.protocol.packets.window.CloseWindow.class, "CloseWindow");

    /** The {@code CommandTreeSync} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.CommandTreeSync> COMMAND_TREE_SYNC =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.CommandTreeSync.class, "CommandTreeSync");

    /** The {@code ConnectAccept} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.auth.ConnectAccept> CONNECT_ACCEPT =
        new ToClient<>(com.hypixel.hytale.protocol.packets.auth.ConnectAccept.class, "ConnectAccept");

    /** The {@code CustomHud} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.CustomHud> CUSTOM_HUD =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.CustomHud.class, "CustomHud");

    /** The {@code CustomPage} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.CustomPage> CUSTOM_PAGE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.CustomPage.class, "CustomPage");

    /** The {@code DamageInfo} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.DamageInfo> DAMAGE_INFO =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.DamageInfo.class, "DamageInfo");

    /** The {@code DismountNPC} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interaction.DismountNPC> DISMOUNT_NPC =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interaction.DismountNPC.class, "DismountNPC");

    /** The {@code DisplayDebug} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.DisplayDebug> DISPLAY_DEBUG =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.DisplayDebug.class, "DisplayDebug");

    /** The {@code EditorBlocksChange} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.EditorBlocksChange> EDITOR_BLOCKS_CHANGE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.EditorBlocksChange.class, "EditorBlocksChange");

    /** The {@code EntityUpdates} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.entities.EntityUpdates> ENTITY_UPDATES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.entities.EntityUpdates.class, "EntityUpdates");

    /** The {@code FailureReply} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.FailureReply> FAILURE_REPLY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.FailureReply.class, "FailureReply");

    /** The {@code HideEventTitle} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.HideEventTitle> HIDE_EVENT_TITLE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.HideEventTitle.class, "HideEventTitle");

    /** The {@code HideTriggerVolumePastePrefabPreview} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.HideTriggerVolumePastePrefabPreview> HIDE_TRIGGER_VOLUME_PASTE_PREFAB_PREVIEW =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.HideTriggerVolumePastePrefabPreview.class, "HideTriggerVolumePastePrefabPreview");

    /** The {@code InitViewModelTypes} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.InitViewModelTypes> INIT_VIEW_MODEL_TYPES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.InitViewModelTypes.class, "InitViewModelTypes");

    /** The {@code JoinWorld} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.JoinWorld> JOIN_WORLD =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.JoinWorld.class, "JoinWorld");

    /** The {@code KillFeedMessage} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.KillFeedMessage> KILL_FEED_MESSAGE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.KillFeedMessage.class, "KillFeedMessage");

    /** The {@code MountNPC} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interaction.MountNPC> MOUNT_NPC =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interaction.MountNPC.class, "MountNPC");

    /** The {@code NetworkTick} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.connection.NetworkTick> NETWORK_TICK =
        new ToClient<>(com.hypixel.hytale.protocol.packets.connection.NetworkTick.class, "NetworkTick");

    /** The {@code Notification} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.Notification> NOTIFICATION =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.Notification.class, "Notification");

    /** The {@code OpenChapterRewardsPage} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.OpenChapterRewardsPage> OPEN_CHAPTER_REWARDS_PAGE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.OpenChapterRewardsPage.class, "OpenChapterRewardsPage");

    /** The {@code OpenChatWithCommand} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.OpenChatWithCommand> OPEN_CHAT_WITH_COMMAND =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.OpenChatWithCommand.class, "OpenChatWithCommand");

    /** The {@code OpenPortalActivePage} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.OpenPortalActivePage> OPEN_PORTAL_ACTIVE_PAGE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.OpenPortalActivePage.class, "OpenPortalActivePage");

    /** The {@code OpenPortalErrorPage} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.OpenPortalErrorPage> OPEN_PORTAL_ERROR_PAGE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.OpenPortalErrorPage.class, "OpenPortalErrorPage");

    /** The {@code OpenPortalSummonPage} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.OpenPortalSummonPage> OPEN_PORTAL_SUMMON_PAGE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.OpenPortalSummonPage.class, "OpenPortalSummonPage");

    /** The {@code OpenWindow} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.window.OpenWindow> OPEN_WINDOW =
        new ToClient<>(com.hypixel.hytale.protocol.packets.window.OpenWindow.class, "OpenWindow");

    /** The {@code PasswordAccepted} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.auth.PasswordAccepted> PASSWORD_ACCEPTED =
        new ToClient<>(com.hypixel.hytale.protocol.packets.auth.PasswordAccepted.class, "PasswordAccepted");

    /** The {@code PasswordRejected} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.auth.PasswordRejected> PASSWORD_REJECTED =
        new ToClient<>(com.hypixel.hytale.protocol.packets.auth.PasswordRejected.class, "PasswordRejected");

    /** The {@code Ping} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.connection.Ping> PING =
        new ToClient<>(com.hypixel.hytale.protocol.packets.connection.Ping.class, "Ping");

    /** The {@code PlayAnimation} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.entities.PlayAnimation> PLAY_ANIMATION =
        new ToClient<>(com.hypixel.hytale.protocol.packets.entities.PlayAnimation.class, "PlayAnimation");

    /** The {@code PlayCameraSequence} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.camera.PlayCameraSequence> PLAY_CAMERA_SEQUENCE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.camera.PlayCameraSequence.class, "PlayCameraSequence");

    /** The {@code PlayInteractionFor} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interaction.PlayInteractionFor> PLAY_INTERACTION_FOR =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interaction.PlayInteractionFor.class, "PlayInteractionFor");

    /** The {@code PlaySoundEvent2D} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.PlaySoundEvent2D> PLAY_SOUND_EVENT2_D =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.PlaySoundEvent2D.class, "PlaySoundEvent2D");

    /** The {@code PlaySoundEvent3D} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.PlaySoundEvent3D> PLAY_SOUND_EVENT3_D =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.PlaySoundEvent3D.class, "PlaySoundEvent3D");

    /** The {@code PlaySoundEventEntity} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.PlaySoundEventEntity> PLAY_SOUND_EVENT_ENTITY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.PlaySoundEventEntity.class, "PlaySoundEventEntity");

    /** The {@code PlaySoundEventLocalPlayer} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.PlaySoundEventLocalPlayer> PLAY_SOUND_EVENT_LOCAL_PLAYER =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.PlaySoundEventLocalPlayer.class, "PlaySoundEventLocalPlayer");

    /** The {@code PointToolCreateResponse} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.PointToolCreateResponse> POINT_TOOL_CREATE_RESPONSE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.PointToolCreateResponse.class, "PointToolCreateResponse");

    /** The {@code PointToolSelection} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.PointToolSelection> POINT_TOOL_SELECTION =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.PointToolSelection.class, "PointToolSelection");

    /** The {@code PostMusicEvent} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.PostMusicEvent> POST_MUSIC_EVENT =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.PostMusicEvent.class, "PostMusicEvent");

    /** The {@code RelayedVoiceData} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.voice.RelayedVoiceData> RELAYED_VOICE_DATA =
        new ToClient<>(com.hypixel.hytale.protocol.packets.voice.RelayedVoiceData.class, "RelayedVoiceData");

    /** The {@code RemoveAssets} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.setup.RemoveAssets> REMOVE_ASSETS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.setup.RemoveAssets.class, "RemoveAssets");

    /** The {@code RemoveFromServerPlayerList} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.RemoveFromServerPlayerList> REMOVE_FROM_SERVER_PLAYER_LIST =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.RemoveFromServerPlayerList.class, "RemoveFromServerPlayerList");

    /** The {@code RemovePointDisplay} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.RemovePointDisplay> REMOVE_POINT_DISPLAY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.RemovePointDisplay.class, "RemovePointDisplay");

    /** The {@code RemoveRecurringWorldEvents} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.RemoveRecurringWorldEvents> REMOVE_RECURRING_WORLD_EVENTS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.RemoveRecurringWorldEvents.class, "RemoveRecurringWorldEvents");

    /** The {@code RemoveTriggerVolumeDisplay} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.RemoveTriggerVolumeDisplay> REMOVE_TRIGGER_VOLUME_DISPLAY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.RemoveTriggerVolumeDisplay.class, "RemoveTriggerVolumeDisplay");

    /** The {@code RequestCommonAssetsRebuild} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.setup.RequestCommonAssetsRebuild> REQUEST_COMMON_ASSETS_REBUILD =
        new ToClient<>(com.hypixel.hytale.protocol.packets.setup.RequestCommonAssetsRebuild.class, "RequestCommonAssetsRebuild");

    /** The {@code RequestInsecurePlayerOptions} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.connection.RequestInsecurePlayerOptions> REQUEST_INSECURE_PLAYER_OPTIONS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.connection.RequestInsecurePlayerOptions.class, "RequestInsecurePlayerOptions");

    /** The {@code RequestServerAccess} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.serveraccess.RequestServerAccess> REQUEST_SERVER_ACCESS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.serveraccess.RequestServerAccess.class, "RequestServerAccess");

    /** The {@code ResetUserInterfaceState} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.ResetUserInterfaceState> RESET_USER_INTERFACE_STATE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.ResetUserInterfaceState.class, "ResetUserInterfaceState");

    /** The {@code ReticleEvent} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.ReticleEvent> RETICLE_EVENT =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.ReticleEvent.class, "ReticleEvent");

    /** The {@code SelfGrantEntitlement} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.SelfGrantEntitlement> SELF_GRANT_ENTITLEMENT =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.SelfGrantEntitlement.class, "SelfGrantEntitlement");

    /** The {@code ServerAuthToken} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.auth.ServerAuthToken> SERVER_AUTH_TOKEN =
        new ToClient<>(com.hypixel.hytale.protocol.packets.auth.ServerAuthToken.class, "ServerAuthToken");

    /** The {@code ServerDisconnect} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.connection.ServerDisconnect> SERVER_DISCONNECT =
        new ToClient<>(com.hypixel.hytale.protocol.packets.connection.ServerDisconnect.class, "ServerDisconnect");

    /** The {@code ServerInfo} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.ServerInfo> SERVER_INFO =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.ServerInfo.class, "ServerInfo");

    /** The {@code ServerMessage} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.ServerMessage> SERVER_MESSAGE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.ServerMessage.class, "ServerMessage");

    /** The {@code ServerSetBlock} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.ServerSetBlock> SERVER_SET_BLOCK =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.ServerSetBlock.class, "ServerSetBlock");

    /** The {@code ServerSetBlocks} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.ServerSetBlocks> SERVER_SET_BLOCKS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.ServerSetBlocks.class, "ServerSetBlocks");

    /** The {@code ServerSetFluid} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.ServerSetFluid> SERVER_SET_FLUID =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.ServerSetFluid.class, "ServerSetFluid");

    /** The {@code ServerSetFluids} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.ServerSetFluids> SERVER_SET_FLUIDS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.ServerSetFluids.class, "ServerSetFluids");

    /** The {@code ServerSetHeight} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.ServerSetHeight> SERVER_SET_HEIGHT =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.ServerSetHeight.class, "ServerSetHeight");

    /** The {@code ServerSetHeights} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.ServerSetHeights> SERVER_SET_HEIGHTS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.ServerSetHeights.class, "ServerSetHeights");

    /** The {@code ServerSetPaused} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.ServerSetPaused> SERVER_SET_PAUSED =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.ServerSetPaused.class, "ServerSetPaused");

    /** The {@code ServerTags} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.setup.ServerTags> SERVER_TAGS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.setup.ServerTags.class, "ServerTags");

    /** The {@code SetAbsentChunks} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.SetAbsentChunks> SET_ABSENT_CHUNKS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.SetAbsentChunks.class, "SetAbsentChunks");

    /** The {@code SetActiveSlot} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.inventory.SetActiveSlot> SET_ACTIVE_SLOT =
        new ToClient<>(com.hypixel.hytale.protocol.packets.inventory.SetActiveSlot.class, "SetActiveSlot");

    /** The {@code SetAudioState} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.SetAudioState> SET_AUDIO_STATE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.SetAudioState.class, "SetAudioState");

    /** The {@code SetBlockAnimationSpeeds} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.SetBlockAnimationSpeeds> SET_BLOCK_ANIMATION_SPEEDS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.SetBlockAnimationSpeeds.class, "SetBlockAnimationSpeeds");

    /** The {@code SetBlockMusicEmitter} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.SetBlockMusicEmitter> SET_BLOCK_MUSIC_EMITTER =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.SetBlockMusicEmitter.class, "SetBlockMusicEmitter");

    /** The {@code SetBlockPlacementOverride} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.SetBlockPlacementOverride> SET_BLOCK_PLACEMENT_OVERRIDE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.SetBlockPlacementOverride.class, "SetBlockPlacementOverride");

    /** The {@code SetChunk} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.SetChunk> SET_CHUNK =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.SetChunk.class, "SetChunk");

    /** The {@code SetChunkEnvironments} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.SetChunkEnvironments> SET_CHUNK_ENVIRONMENTS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.SetChunkEnvironments.class, "SetChunkEnvironments");

    /** The {@code SetChunkHeightmap} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.SetChunkHeightmap> SET_CHUNK_HEIGHTMAP =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.SetChunkHeightmap.class, "SetChunkHeightmap");

    /** The {@code SetChunkTintmap} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.SetChunkTintmap> SET_CHUNK_TINTMAP =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.SetChunkTintmap.class, "SetChunkTintmap");

    /** The {@code SetClientId} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.SetClientId> SET_CLIENT_ID =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.SetClientId.class, "SetClientId");

    /** The {@code SetColumn} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.SetColumn> SET_COLUMN =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.SetColumn.class, "SetColumn");

    /** The {@code SetEntitySeed} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.entities.SetEntitySeed> SET_ENTITY_SEED =
        new ToClient<>(com.hypixel.hytale.protocol.packets.entities.SetEntitySeed.class, "SetEntitySeed");

    /** The {@code SetFluids} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.SetFluids> SET_FLUIDS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.SetFluids.class, "SetFluids");

    /** The {@code SetFlyCameraMode} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.camera.SetFlyCameraMode> SET_FLY_CAMERA_MODE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.camera.SetFlyCameraMode.class, "SetFlyCameraMode");

    /** The {@code SetGameMode} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.SetGameMode> SET_GAME_MODE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.SetGameMode.class, "SetGameMode");

    /** The {@code SetMachinimaActorModel} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.machinima.SetMachinimaActorModel> SET_MACHINIMA_ACTOR_MODEL =
        new ToClient<>(com.hypixel.hytale.protocol.packets.machinima.SetMachinimaActorModel.class, "SetMachinimaActorModel");

    /** The {@code SetMovementStates} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.SetMovementStates> SET_MOVEMENT_STATES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.SetMovementStates.class, "SetMovementStates");

    /** The {@code SetNoClip} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.SetNoClip> SET_NO_CLIP =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.SetNoClip.class, "SetNoClip");

    /** The {@code SetPage} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.SetPage> SET_PAGE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.SetPage.class, "SetPage");

    /** The {@code SetServerCamera} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.camera.SetServerCamera> SET_SERVER_CAMERA =
        new ToClient<>(com.hypixel.hytale.protocol.packets.camera.SetServerCamera.class, "SetServerCamera");

    /** The {@code SetTimeDilation} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.setup.SetTimeDilation> SET_TIME_DILATION =
        new ToClient<>(com.hypixel.hytale.protocol.packets.setup.SetTimeDilation.class, "SetTimeDilation");

    /** The {@code SetUpdateRate} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.setup.SetUpdateRate> SET_UPDATE_RATE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.setup.SetUpdateRate.class, "SetUpdateRate");

    /** The {@code ShowEventTitle} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.ShowEventTitle> SHOW_EVENT_TITLE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.ShowEventTitle.class, "ShowEventTitle");

    /** The {@code ShowTriggerVolumePastePrefabPreview} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.ShowTriggerVolumePastePrefabPreview> SHOW_TRIGGER_VOLUME_PASTE_PREFAB_PREVIEW =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.ShowTriggerVolumePastePrefabPreview.class, "ShowTriggerVolumePastePrefabPreview");

    /** The {@code SmartMoveItemStack} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.inventory.SmartMoveItemStack> SMART_MOVE_ITEM_STACK =
        new ToClient<>(com.hypixel.hytale.protocol.packets.inventory.SmartMoveItemStack.class, "SmartMoveItemStack");

    /** The {@code SpawnBlockParticleSystem} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.SpawnBlockParticleSystem> SPAWN_BLOCK_PARTICLE_SYSTEM =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.SpawnBlockParticleSystem.class, "SpawnBlockParticleSystem");

    /** The {@code SpawnModelParticles} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.entities.SpawnModelParticles> SPAWN_MODEL_PARTICLES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.entities.SpawnModelParticles.class, "SpawnModelParticles");

    /** The {@code SpawnParticleSystem} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.SpawnParticleSystem> SPAWN_PARTICLE_SYSTEM =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.SpawnParticleSystem.class, "SpawnParticleSystem");

    /** The {@code StreamOpenResponse} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.stream.StreamOpenResponse> STREAM_OPEN_RESPONSE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.stream.StreamOpenResponse.class, "StreamOpenResponse");

    /** The {@code SuccessReply} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.asseteditor.SuccessReply> SUCCESS_REPLY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.asseteditor.SuccessReply.class, "SuccessReply");

    /** The {@code SyncInteractionChains} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interaction.SyncInteractionChains> SYNC_INTERACTION_CHAINS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interaction.SyncInteractionChains.class, "SyncInteractionChains");

    /** The {@code TrackOrUpdateObjective} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.TrackOrUpdateObjective> TRACK_OR_UPDATE_OBJECTIVE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.TrackOrUpdateObjective.class, "TrackOrUpdateObjective");

    /** The {@code TriggerVolumeToolCreateResponse} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolCreateResponse> TRIGGER_VOLUME_TOOL_CREATE_RESPONSE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolCreateResponse.class, "TriggerVolumeToolCreateResponse");

    /** The {@code TriggerVolumeToolGroupCreateResponse} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolGroupCreateResponse> TRIGGER_VOLUME_TOOL_GROUP_CREATE_RESPONSE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolGroupCreateResponse.class, "TriggerVolumeToolGroupCreateResponse");

    /** The {@code TriggerVolumeToolSelection} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolSelection> TRIGGER_VOLUME_TOOL_SELECTION =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.TriggerVolumeToolSelection.class, "TriggerVolumeToolSelection");

    /** The {@code UnloadChunk} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.UnloadChunk> UNLOAD_CHUNK =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.UnloadChunk.class, "UnloadChunk");

    /** The {@code UnloadChunks} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.UnloadChunks> UNLOAD_CHUNKS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.UnloadChunks.class, "UnloadChunks");

    /** The {@code UnloadSection} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.UnloadSection> UNLOAD_SECTION =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.UnloadSection.class, "UnloadSection");

    /** The {@code UntrackObjective} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UntrackObjective> UNTRACK_OBJECTIVE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UntrackObjective.class, "UntrackObjective");

    /** The {@code UpdateAbilityKeywords} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateAbilityKeywords> UPDATE_ABILITY_KEYWORDS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateAbilityKeywords.class, "UpdateAbilityKeywords");

    /** The {@code UpdateAmbienceFX} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateAmbienceFX> UPDATE_AMBIENCE_FX =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateAmbienceFX.class, "UpdateAmbienceFX");

    /** The {@code UpdateAnchorUI} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.UpdateAnchorUI> UPDATE_ANCHOR_UI =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.UpdateAnchorUI.class, "UpdateAnchorUI");

    /** The {@code UpdateAudioCategories} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateAudioCategories> UPDATE_AUDIO_CATEGORIES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateAudioCategories.class, "UpdateAudioCategories");

    /** The {@code UpdateAudioStates} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateAudioStates> UPDATE_AUDIO_STATES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateAudioStates.class, "UpdateAudioStates");

    /** The {@code UpdateBeamConfigs} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateBeamConfigs> UPDATE_BEAM_CONFIGS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateBeamConfigs.class, "UpdateBeamConfigs");

    /** The {@code UpdateBlockBreakingDecals} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateBlockBreakingDecals> UPDATE_BLOCK_BREAKING_DECALS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateBlockBreakingDecals.class, "UpdateBlockBreakingDecals");

    /** The {@code UpdateBlockDamage} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.UpdateBlockDamage> UPDATE_BLOCK_DAMAGE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.UpdateBlockDamage.class, "UpdateBlockDamage");

    /** The {@code UpdateBlockDamages} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.UpdateBlockDamages> UPDATE_BLOCK_DAMAGES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.UpdateBlockDamages.class, "UpdateBlockDamages");

    /** The {@code UpdateBlockGroups} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateBlockGroups> UPDATE_BLOCK_GROUPS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateBlockGroups.class, "UpdateBlockGroups");

    /** The {@code UpdateBlockHitboxes} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateBlockHitboxes> UPDATE_BLOCK_HITBOXES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateBlockHitboxes.class, "UpdateBlockHitboxes");

    /** The {@code UpdateBlockParticleSets} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateBlockParticleSets> UPDATE_BLOCK_PARTICLE_SETS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateBlockParticleSets.class, "UpdateBlockParticleSets");

    /** The {@code UpdateBlockSets} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateBlockSets> UPDATE_BLOCK_SETS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateBlockSets.class, "UpdateBlockSets");

    /** The {@code UpdateBlockSoundSets} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateBlockSoundSets> UPDATE_BLOCK_SOUND_SETS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateBlockSoundSets.class, "UpdateBlockSoundSets");

    /** The {@code UpdateBlockTypes} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateBlockTypes> UPDATE_BLOCK_TYPES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateBlockTypes.class, "UpdateBlockTypes");

    /** The {@code UpdateBossBar} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.UpdateBossBar> UPDATE_BOSS_BAR =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.UpdateBossBar.class, "UpdateBossBar");

    /** The {@code UpdateCameraShake} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateCameraShake> UPDATE_CAMERA_SHAKE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateCameraShake.class, "UpdateCameraShake");

    /** The {@code UpdateClientRuleVolumes} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.UpdateClientRuleVolumes> UPDATE_CLIENT_RULE_VOLUMES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.UpdateClientRuleVolumes.class, "UpdateClientRuleVolumes");

    /** The {@code UpdateConnectedBlockRuleSets} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateConnectedBlockRuleSets> UPDATE_CONNECTED_BLOCK_RULE_SETS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateConnectedBlockRuleSets.class, "UpdateConnectedBlockRuleSets");

    /** The {@code UpdateEditorTimeOverride} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.UpdateEditorTimeOverride> UPDATE_EDITOR_TIME_OVERRIDE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.UpdateEditorTimeOverride.class, "UpdateEditorTimeOverride");

    /** The {@code UpdateEditorWeatherOverride} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.UpdateEditorWeatherOverride> UPDATE_EDITOR_WEATHER_OVERRIDE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.UpdateEditorWeatherOverride.class, "UpdateEditorWeatherOverride");

    /** The {@code UpdateEmotes} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateEmotes> UPDATE_EMOTES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateEmotes.class, "UpdateEmotes");

    /** The {@code UpdateEntityEffects} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateEntityEffects> UPDATE_ENTITY_EFFECTS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateEntityEffects.class, "UpdateEntityEffects");

    /** The {@code UpdateEntityStatTypes} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateEntityStatTypes> UPDATE_ENTITY_STAT_TYPES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateEntityStatTypes.class, "UpdateEntityStatTypes");

    /** The {@code UpdateEntityUIComponents} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateEntityUIComponents> UPDATE_ENTITY_UICOMPONENTS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateEntityUIComponents.class, "UpdateEntityUIComponents");

    /** The {@code UpdateEnvironments} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateEnvironments> UPDATE_ENVIRONMENTS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateEnvironments.class, "UpdateEnvironments");

    /** The {@code UpdateEqualizerEffects} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateEqualizerEffects> UPDATE_EQUALIZER_EFFECTS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateEqualizerEffects.class, "UpdateEqualizerEffects");

    /** The {@code UpdateFeatures} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.setup.UpdateFeatures> UPDATE_FEATURES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.setup.UpdateFeatures.class, "UpdateFeatures");

    /** The {@code UpdateFieldcraftCategories} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateFieldcraftCategories> UPDATE_FIELDCRAFT_CATEGORIES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateFieldcraftCategories.class, "UpdateFieldcraftCategories");

    /** The {@code UpdateFluids} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateFluids> UPDATE_FLUIDS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateFluids.class, "UpdateFluids");

    /** The {@code UpdateFluidFX} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateFluidFX> UPDATE_FLUID_FX =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateFluidFX.class, "UpdateFluidFX");

    /** The {@code UpdateForcedMusic} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.UpdateForcedMusic> UPDATE_FORCED_MUSIC =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.UpdateForcedMusic.class, "UpdateForcedMusic");

    /** The {@code UpdateHitboxCollisionConfig} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateHitboxCollisionConfig> UPDATE_HITBOX_COLLISION_CONFIG =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateHitboxCollisionConfig.class, "UpdateHitboxCollisionConfig");

    /** The {@code UpdateInteractions} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateInteractions> UPDATE_INTERACTIONS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateInteractions.class, "UpdateInteractions");

    /** The {@code UpdateItems} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateItems> UPDATE_ITEMS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateItems.class, "UpdateItems");

    /** The {@code UpdateItemCategories} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateItemCategories> UPDATE_ITEM_CATEGORIES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateItemCategories.class, "UpdateItemCategories");

    /** The {@code UpdateItemPlayerAnimations} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateItemPlayerAnimations> UPDATE_ITEM_PLAYER_ANIMATIONS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateItemPlayerAnimations.class, "UpdateItemPlayerAnimations");

    /** The {@code UpdateItemQualities} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateItemQualities> UPDATE_ITEM_QUALITIES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateItemQualities.class, "UpdateItemQualities");

    /** The {@code UpdateItemReticles} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateItemReticles> UPDATE_ITEM_RETICLES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateItemReticles.class, "UpdateItemReticles");

    /** The {@code UpdateItemSoundSets} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateItemSoundSets> UPDATE_ITEM_SOUND_SETS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateItemSoundSets.class, "UpdateItemSoundSets");

    /** The {@code UpdateKnownRecipes} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.UpdateKnownRecipes> UPDATE_KNOWN_RECIPES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.UpdateKnownRecipes.class, "UpdateKnownRecipes");

    /** The {@code UpdateLivesRemaining} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.UpdateLivesRemaining> UPDATE_LIVES_REMAINING =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.UpdateLivesRemaining.class, "UpdateLivesRemaining");

    /** The {@code UpdateMachinimaScene} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.machinima.UpdateMachinimaScene> UPDATE_MACHINIMA_SCENE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.machinima.UpdateMachinimaScene.class, "UpdateMachinimaScene");

    /** The {@code UpdateMemoriesCount} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.UpdateMemoriesCount> UPDATE_MEMORIES_COUNT =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.UpdateMemoriesCount.class, "UpdateMemoriesCount");

    /** The {@code UpdateMemoriesFeatureStatus} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.UpdateMemoriesFeatureStatus> UPDATE_MEMORIES_FEATURE_STATUS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.UpdateMemoriesFeatureStatus.class, "UpdateMemoriesFeatureStatus");

    /** The {@code UpdateModelvfxs} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateModelvfxs> UPDATE_MODELVFXS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateModelvfxs.class, "UpdateModelvfxs");

    /** The {@code UpdateMovementSettings} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.UpdateMovementSettings> UPDATE_MOVEMENT_SETTINGS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.UpdateMovementSettings.class, "UpdateMovementSettings");

    /** The {@code UpdateMusicContainers} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateMusicContainers> UPDATE_MUSIC_CONTAINERS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateMusicContainers.class, "UpdateMusicContainers");

    /** The {@code UpdateMusicTransitions} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateMusicTransitions> UPDATE_MUSIC_TRANSITIONS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateMusicTransitions.class, "UpdateMusicTransitions");

    /** The {@code UpdateObjectiveTask} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateObjectiveTask> UPDATE_OBJECTIVE_TASK =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateObjectiveTask.class, "UpdateObjectiveTask");

    /** The {@code UpdateParticleSpawners} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateParticleSpawners> UPDATE_PARTICLE_SPAWNERS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateParticleSpawners.class, "UpdateParticleSpawners");

    /** The {@code UpdateParticleSystems} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateParticleSystems> UPDATE_PARTICLE_SYSTEMS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateParticleSystems.class, "UpdateParticleSystems");

    /** The {@code UpdatePhysicalMaterials} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdatePhysicalMaterials> UPDATE_PHYSICAL_MATERIALS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdatePhysicalMaterials.class, "UpdatePhysicalMaterials");

    /** The {@code UpdatePlayerInventory} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.inventory.UpdatePlayerInventory> UPDATE_PLAYER_INVENTORY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.inventory.UpdatePlayerInventory.class, "UpdatePlayerInventory");

    /** The {@code UpdatePointDisplay} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.UpdatePointDisplay> UPDATE_POINT_DISPLAY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.UpdatePointDisplay.class, "UpdatePointDisplay");

    /** The {@code UpdatePortal} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.UpdatePortal> UPDATE_PORTAL =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.UpdatePortal.class, "UpdatePortal");

    /** The {@code UpdatePostFxSettings} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.UpdatePostFxSettings> UPDATE_POST_FX_SETTINGS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.UpdatePostFxSettings.class, "UpdatePostFxSettings");

    /** The {@code UpdateProjectileConfigs} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateProjectileConfigs> UPDATE_PROJECTILE_CONFIGS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateProjectileConfigs.class, "UpdateProjectileConfigs");

    /** The {@code UpdateRecipes} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateRecipes> UPDATE_RECIPES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateRecipes.class, "UpdateRecipes");

    /** The {@code UpdateRecurringWorldEvents} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.UpdateRecurringWorldEvents> UPDATE_RECURRING_WORLD_EVENTS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.UpdateRecurringWorldEvents.class, "UpdateRecurringWorldEvents");

    /** The {@code UpdateRepulsionConfig} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateRepulsionConfig> UPDATE_REPULSION_CONFIG =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateRepulsionConfig.class, "UpdateRepulsionConfig");

    /** The {@code UpdateResourceTypes} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateResourceTypes> UPDATE_RESOURCE_TYPES =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateResourceTypes.class, "UpdateResourceTypes");

    /** The {@code UpdateReverbEffects} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateReverbEffects> UPDATE_REVERB_EFFECTS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateReverbEffects.class, "UpdateReverbEffects");

    /** The {@code UpdateRootInteractions} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateRootInteractions> UPDATE_ROOT_INTERACTIONS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateRootInteractions.class, "UpdateRootInteractions");

    /** The {@code UpdateServersideHud} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.UpdateServersideHud> UPDATE_SERVERSIDE_HUD =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.UpdateServersideHud.class, "UpdateServersideHud");

    /** The {@code UpdateServersideUIPage} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.UpdateServersideUIPage> UPDATE_SERVERSIDE_UIPAGE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.UpdateServersideUIPage.class, "UpdateServersideUIPage");

    /** The {@code UpdateServerPlayerList} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.UpdateServerPlayerList> UPDATE_SERVER_PLAYER_LIST =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.UpdateServerPlayerList.class, "UpdateServerPlayerList");

    /** The {@code UpdateServerPlayerListPing} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.UpdateServerPlayerListPing> UPDATE_SERVER_PLAYER_LIST_PING =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.UpdateServerPlayerListPing.class, "UpdateServerPlayerListPing");

    /** The {@code UpdateSleepState} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.UpdateSleepState> UPDATE_SLEEP_STATE =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.UpdateSleepState.class, "UpdateSleepState");

    /** The {@code UpdateSoundEvents} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateSoundEvents> UPDATE_SOUND_EVENTS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateSoundEvents.class, "UpdateSoundEvents");

    /** The {@code UpdateSoundSets} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateSoundSets> UPDATE_SOUND_SETS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateSoundSets.class, "UpdateSoundSets");

    /** The {@code UpdateStingers} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateStingers> UPDATE_STINGERS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateStingers.class, "UpdateStingers");

    /** The {@code UpdateSunSettings} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.UpdateSunSettings> UPDATE_SUN_SETTINGS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.UpdateSunSettings.class, "UpdateSunSettings");

    /** The {@code UpdateTagPatterns} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateTagPatterns> UPDATE_TAG_PATTERNS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateTagPatterns.class, "UpdateTagPatterns");

    /** The {@code UpdateTime} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.UpdateTime> UPDATE_TIME =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.UpdateTime.class, "UpdateTime");

    /** The {@code UpdateTimeSettings} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.UpdateTimeSettings> UPDATE_TIME_SETTINGS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.UpdateTimeSettings.class, "UpdateTimeSettings");

    /** The {@code UpdateTrails} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateTrails> UPDATE_TRAILS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateTrails.class, "UpdateTrails");

    /** The {@code UpdateTranslations} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateTranslations> UPDATE_TRANSLATIONS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateTranslations.class, "UpdateTranslations");

    /** The {@code UpdateTriggerVolumeDisplay} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.player.UpdateTriggerVolumeDisplay> UPDATE_TRIGGER_VOLUME_DISPLAY =
        new ToClient<>(com.hypixel.hytale.protocol.packets.player.UpdateTriggerVolumeDisplay.class, "UpdateTriggerVolumeDisplay");

    /** The {@code UpdateUnarmedInteractions} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateUnarmedInteractions> UPDATE_UNARMED_INTERACTIONS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateUnarmedInteractions.class, "UpdateUnarmedInteractions");

    /** The {@code UpdateViewBobbing} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateViewBobbing> UPDATE_VIEW_BOBBING =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateViewBobbing.class, "UpdateViewBobbing");

    /** The {@code UpdateVisibleHudComponents} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.UpdateVisibleHudComponents> UPDATE_VISIBLE_HUD_COMPONENTS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.UpdateVisibleHudComponents.class, "UpdateVisibleHudComponents");

    /** The {@code UpdateWeather} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.UpdateWeather> UPDATE_WEATHER =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.UpdateWeather.class, "UpdateWeather");

    /** The {@code UpdateWeathers} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.assets.UpdateWeathers> UPDATE_WEATHERS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.assets.UpdateWeathers.class, "UpdateWeathers");

    /** The {@code UpdateWindow} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.window.UpdateWindow> UPDATE_WINDOW =
        new ToClient<>(com.hypixel.hytale.protocol.packets.window.UpdateWindow.class, "UpdateWindow");

    /** The {@code UpdateWorldMap} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.worldmap.UpdateWorldMap> UPDATE_WORLD_MAP =
        new ToClient<>(com.hypixel.hytale.protocol.packets.worldmap.UpdateWorldMap.class, "UpdateWorldMap");

    /** The {@code UpdateWorldMapSettings} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.worldmap.UpdateWorldMapSettings> UPDATE_WORLD_MAP_SETTINGS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.worldmap.UpdateWorldMapSettings.class, "UpdateWorldMapSettings");

    /** The {@code ViewRadius} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.setup.ViewRadius> VIEW_RADIUS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.setup.ViewRadius.class, "ViewRadius");

    /** The {@code VoiceConfig} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.voice.VoiceConfig> VOICE_CONFIG =
        new ToClient<>(com.hypixel.hytale.protocol.packets.voice.VoiceConfig.class, "VoiceConfig");

    /** The {@code WorldGameplayConfig} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.world.WorldGameplayConfig> WORLD_GAMEPLAY_CONFIG =
        new ToClient<>(com.hypixel.hytale.protocol.packets.world.WorldGameplayConfig.class, "WorldGameplayConfig");

    /** The {@code WorldLoadFinished} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.setup.WorldLoadFinished> WORLD_LOAD_FINISHED =
        new ToClient<>(com.hypixel.hytale.protocol.packets.setup.WorldLoadFinished.class, "WorldLoadFinished");

    /** The {@code WorldLoadProgress} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.setup.WorldLoadProgress> WORLD_LOAD_PROGRESS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.setup.WorldLoadProgress.class, "WorldLoadProgress");

    /** The {@code WorldSavingStatus} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.interface_.WorldSavingStatus> WORLD_SAVING_STATUS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.interface_.WorldSavingStatus.class, "WorldSavingStatus");

    /** The {@code WorldSettings} packet. */
    public static final ToClient<com.hypixel.hytale.protocol.packets.setup.WorldSettings> WORLD_SETTINGS =
        new ToClient<>(com.hypixel.hytale.protocol.packets.setup.WorldSettings.class, "WorldSettings");

    private final Class<T> type;
    private final String name;

    private ToClient(Class<T> type, String name) {
        this.type = type;
        this.name = name;
    }

    /**
     * The packet class this token stands for.
     *
     * @return the packet class
     */
    public Class<T> type() {
        return type;
    }

    /**
     * The packet's name, as the registry spells it.
     *
     * @return the packet name
     */
    public String name() {
        return name;
    }
}
