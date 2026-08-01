package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.BlockPosition;
import com.hypixel.hytale.protocol.BlockRotation;
import com.hypixel.hytale.protocol.MouseButtonEvent;
import com.hypixel.hytale.protocol.MouseButtonState;
import com.hypixel.hytale.protocol.MouseButtonType;
import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.Rotation;
import com.hypixel.hytale.protocol.WorldInteraction;
import com.hypixel.hytale.protocol.packets.entities.PlayEmote;
import com.hypixel.hytale.protocol.packets.interaction.DismountNPC;
import com.hypixel.hytale.protocol.packets.interaction.SyncInteractionChain;
import com.hypixel.hytale.protocol.packets.interaction.SyncInteractionChains;
import com.hypixel.hytale.protocol.packets.player.ClientPlaceBlock;
import com.hypixel.hytale.protocol.packets.player.MouseInteraction;
import com.hypixel.hytale.protocol.packets.player.SelectionToolShowTriggerVolumes;
import com.hypixel.hytale.protocol.packets.player.SyncPlayerPreferences;
import com.hypixel.hytale.protocol.packets.world.SetPaused;
import net.haro0.hytale.hyunit.testkit.SemanticAction;
import net.haro0.hytale.hyunit.testkit.Sends;
import net.haro0.hytale.hyunit.testkit.Uncalibrated;
import net.haro0.hytale.hyunit.testkit.units.ButtonState;
import net.haro0.hytale.hyunit.testkit.units.MouseButton;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

/**
 * The typed interaction sends, reached from {@link TestPlayer#interaction()}.
 *
 * <p>Everything a player does to the world that is not movement or inventory: mouse gestures,
 * placing blocks, riding, emoting, and the client-side state the server needs to keep in step.
 *
 * <p>The gestures that read as intent — {@link #attack}, {@link #interact}, {@link #useHeldItem} —
 * sit here too, on top of {@link #click}: a click with a button and a press state is the wire, and
 * swinging at what is in front of you is the same thing said in the player's own terms.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class BotInteraction {

    private final TestPlayer player;

    /**
     * Clicks a block, which is how breaking and using are expressed on the wire.
     *
     * @param x block x
     * @param y block y
     * @param z block z
     * @param button which mouse button
     * @param state pressed or released
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer clickBlock(int x, int y, int z, MouseButton button, ButtonState state)
            throws Exception {
        MouseInteraction interaction = new MouseInteraction();
        interaction.clientTimestamp = System.currentTimeMillis();
        interaction.activeSlot = player.activeSlot;

        MouseButtonEvent event = new MouseButtonEvent();
        event.mouseButtonType = MouseButtonType.fromValue(button.wireValue());
        event.state = MouseButtonState.fromValue(state.wireValue());
        event.clicks = 1;
        interaction.mouseButton = event;

        WorldInteraction target = new WorldInteraction();
        target.blockPosition = new BlockPosition(x, y, z);
        target.blockRotation = new BlockRotation(Rotation.None, Rotation.None, Rotation.None);
        interaction.worldInteraction = target;

        return send(interaction);
    }

    /**
     * Presses and releases the left button on a block, the client's break gesture.
     *
     * @param x block x
     * @param y block y
     * @param z block z
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer breakBlock(int x, int y, int z) throws Exception {
        clickBlock(x, y, z, MouseButton.LEFT, ButtonState.PRESSED);
        return clickBlock(x, y, z, MouseButton.LEFT, ButtonState.RELEASED);
    }

    /**
     * Right-clicks a block, the client's use gesture.
     *
     * @param x block x
     * @param y block y
     * @param z block z
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer useBlock(int x, int y, int z) throws Exception {
        clickBlock(x, y, z, MouseButton.RIGHT, ButtonState.PRESSED);
        return clickBlock(x, y, z, MouseButton.RIGHT, ButtonState.RELEASED);
    }

    /**
     * Clicks with nothing under the crosshair, leaving the server to decide what — if anything —
     * the gesture landed on.
     *
     * @param button which mouse button
     * @param state pressed or released
     * @param itemInHandId the item the client believes is held, or null to leave it unset
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer click(MouseButton button, ButtonState state, String itemInHandId)
            throws Exception {
        MouseInteraction interaction = new MouseInteraction();
        interaction.clientTimestamp = System.currentTimeMillis();
        interaction.activeSlot = player.activeSlot;
        interaction.itemInHandId = itemInHandId;

        MouseButtonEvent event = new MouseButtonEvent();
        event.mouseButtonType = MouseButtonType.fromValue(button.wireValue());
        event.state = MouseButtonState.fromValue(state.wireValue());
        event.clicks = 1;
        interaction.mouseButton = event;

        return send(interaction);
    }

    /**
     * Places a block, identified by its numeric block type id.
     *
     * <p>The wire format carries an id rather than a name. Resolve one with
     * {@code world.raw()} and the server's block registry, or place blocks directly with
     * {@link TestWorld#setBlock} when the goal is world state rather than client behaviour.
     *
     * @param x block x
     * @param y block y
     * @param z block z
     * @param blockTypeId numeric block type id
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ClientPlaceBlock.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer placeBlock(int x, int y, int z, int blockTypeId) throws Exception {
        ClientPlaceBlock place = new ClientPlaceBlock();
        place.position = new BlockPosition(x, y, z);
        place.rotation = new BlockRotation(Rotation.None, Rotation.None, Rotation.None);
        place.placedBlockId = blockTypeId;
        return send(place);
    }

    /**
     * Gets off whatever the player is riding.
     *
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(DismountNPC.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer dismount() throws Exception {
        return send(new DismountNPC());
    }

    /**
     * Plays an emote.
     *
     * @param emoteId the emote to play
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(PlayEmote.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer emote(String emoteId) throws Exception {
        return send(new PlayEmote(emoteId));
    }

    /**
     * Asks the server to pause or resume, which only a client with the authority to do so may.
     *
     * @param paused whether the world should be paused
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SetPaused.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer setPaused(boolean paused) throws Exception {
        SetPaused pause = new SetPaused();
        pause.paused = paused;
        return send(pause);
    }

    /**
     * Turns the selection tool's trigger-volume overlay on or off.
     *
     * @param active whether volumes are shown
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SelectionToolShowTriggerVolumes.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer showTriggerVolumes(boolean active) throws Exception {
        SelectionToolShowTriggerVolumes show = new SelectionToolShowTriggerVolumes();
        show.active = active;
        return send(show);
    }

    /**
     * Reports the client's view of its interaction chains, which is how it keeps long multi-step
     * interactions in step with the server.
     *
     * <p>Takes the protocol structs directly: a chain carries eighteen fields whose population no
     * recording covers, so there is nothing to model them as yet.
     *
     * @param updates the chains to report
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SyncInteractionChains.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer syncInteractionChains(SyncInteractionChain... updates) throws Exception {
        SyncInteractionChains sync = new SyncInteractionChains();
        sync.updates = updates;
        return send(sync);
    }

    /**
     * Sends the player's client-side preferences.
     *
     * <p>Takes the packet rather than eleven parameters: no recording shows which of these a client
     * actually varies, so naming them individually would dress a guess up as a modelled action.
     * Build one, set the fields the test cares about, and pass it.
     *
     * @param preferences the preferences to report
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SyncPlayerPreferences.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer syncPlayerPreferences(SyncPlayerPreferences preferences) throws Exception {
        return send(preferences);
    }

    /**
     * Swings at whatever is in front of the player: press and release of the left button with no
     * block named.
     *
     * @return this player
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer attack() throws Exception {
        click(MouseButton.LEFT, ButtonState.PRESSED, null);
        return click(MouseButton.LEFT, ButtonState.RELEASED, null);
    }

    /**
     * Right-clicks with nothing named, the gesture for using whatever the player is pointing at.
     * Use {@link #useBlock} instead when the target block is known.
     *
     * @return this player
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer interact() throws Exception {
        click(MouseButton.RIGHT, ButtonState.PRESSED, null);
        return click(MouseButton.RIGHT, ButtonState.RELEASED, null);
    }

    /**
     * Uses the held item, naming it the way a client does so the server can check its own view of
     * the player's hand against the client's.
     *
     * @param itemId the item the player believes it is holding
     * @return this player
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer useHeldItem(String itemId) throws Exception {
        click(MouseButton.RIGHT, ButtonState.PRESSED, itemId);
        return click(MouseButton.RIGHT, ButtonState.RELEASED, itemId);
    }

    private TestPlayer send(Packet packet) throws Exception {
        player.send(packet);
        return player;
    }
}
