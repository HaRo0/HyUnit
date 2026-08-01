package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.InventoryActionType;
import com.hypixel.hytale.protocol.ItemQuantity;
import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.SmartMoveType;
import com.hypixel.hytale.protocol.packets.inventory.DropCreativeItem;
import com.hypixel.hytale.protocol.packets.inventory.DropItemStack;
import com.hypixel.hytale.protocol.packets.inventory.InventoryAction;
import com.hypixel.hytale.protocol.packets.inventory.MoveItemStack;
import com.hypixel.hytale.protocol.packets.inventory.SetActiveSlot;
import com.hypixel.hytale.protocol.packets.inventory.SetCreativeItem;
import com.hypixel.hytale.protocol.packets.inventory.SmartGiveCreativeItem;
import com.hypixel.hytale.protocol.packets.inventory.SmartMoveItemStack;
import com.hypixel.hytale.protocol.packets.inventory.SwitchHotbarBlockSet;
import com.hypixel.hytale.protocol.packets.player.LoadHotbar;
import com.hypixel.hytale.protocol.packets.player.SaveHotbar;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import net.haro0.hytale.hyunit.testkit.SemanticAction;
import net.haro0.hytale.hyunit.testkit.Sends;
import net.haro0.hytale.hyunit.testkit.Uncalibrated;
import net.haro0.hytale.hyunit.testkit.units.SmartMove;
import net.haro0.hytale.hyunit.testkit.units.StackAction;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

/**
 * The typed inventory sends, reached from {@link TestPlayer#inventory()}.
 *
 * <p>Section ids are negative and come from the {@code *_SECTION} constants below; passing one the
 * player does not have disconnects them.
 *
 * <p>The window packets are not here — a window is a server-opened surface rather than a section of
 * the player's own inventory, so they live on {@link TestPlayer#ui()}.
 *
 * <p>{@link #selectHotbarSlot} and {@link #drop} are the two actions phrased the way a player sees
 * them: a place on their own hotbar, with the section understood rather than passed.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class BotInventory {

    /**
     * The player's hotbar. Inventory section ids are negative; passing an id the player does not
     * have disconnects them with "Invalid inventory section ID".
     */
    public static final int HOTBAR_SECTION = InventoryComponent.HOTBAR_SECTION_ID;

    /** The player's main storage section. */
    public static final int STORAGE_SECTION = InventoryComponent.STORAGE_SECTION_ID;

    /** The player's armour section. */
    public static final int ARMOR_SECTION = InventoryComponent.ARMOR_SECTION_ID;

    /** The player's utility section. */
    public static final int UTILITY_SECTION = InventoryComponent.UTILITY_SECTION_ID;

    private final TestPlayer player;

    /**
     * Sends a hotbar-selection packet.
     *
     * <p><strong>The server disconnects the player unless this accompanies a real interaction</strong>
     * ("Attempted to change the hotbar slot without an interaction"), and an id the player does not
     * have gives "Invalid inventory section ID". Prefer {@link #activeSlot(int)} unless the
     * behaviour under test is the packet itself. Section ids come from the {@code *_SECTION}
     * constants on this class.
     *
     * @param inventorySectionId inventory section, e.g. {@link #HOTBAR_SECTION}
     * @param slot slot index within the section
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SetActiveSlot.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer selectSlot(int inventorySectionId, int slot) throws Exception {
        SetActiveSlot select = new SetActiveSlot();
        select.inventorySectionId = inventorySectionId;
        select.activeSlot = slot;
        send(select);
        player.activeSlot = slot;
        return player;
    }

    /**
     * Drops part or all of a stack.
     *
     * @param inventorySectionId inventory section
     * @param slot slot index within the section
     * @param quantity how many to drop
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(DropItemStack.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer dropItem(int inventorySectionId, int slot, int quantity) throws Exception {
        DropItemStack drop = new DropItemStack();
        drop.inventorySectionId = inventorySectionId;
        drop.slotId = slot;
        drop.quantity = quantity;
        return send(drop);
    }

    /**
     * Moves a stack between slots, optionally across sections.
     *
     * @param fromSectionId source section
     * @param fromSlot source slot
     * @param quantity how many to move
     * @param toSectionId destination section
     * @param toSlot destination slot
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(MoveItemStack.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer moveItem(int fromSectionId, int fromSlot, int quantity,
                               int toSectionId, int toSlot) throws Exception {
        MoveItemStack moveItem = new MoveItemStack();
        moveItem.fromSectionId = fromSectionId;
        moveItem.fromSlotId = fromSlot;
        moveItem.quantity = quantity;
        moveItem.toSectionId = toSectionId;
        moveItem.toSlotId = toSlot;
        return send(moveItem);
    }

    /**
     * Moves a stack between two slots of one section.
     *
     * <p>{@link #moveItem} with the section named once. Not a semantic action: the section id is a
     * protocol handle rather than anything the player perceives.
     *
     * @param inventorySectionId the section both slots are in
     * @param fromSlot source slot
     * @param toSlot destination slot
     * @param quantity how many to move
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(MoveItemStack.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer swapSlots(int inventorySectionId, int fromSlot, int toSlot, int quantity)
            throws Exception {
        return moveItem(inventorySectionId, fromSlot, quantity, inventorySectionId, toSlot);
    }

    /**
     * Sets the slot that subsequent interactions report as active, without sending a packet.
     *
     * <p>This is the safe way to change the active slot. The server rejects a bare
     * {@link #selectSlot} with "Attempted to change the hotbar slot without an interaction" and
     * disconnects, because a real client only changes slots as part of an interaction.
     *
     * @param slot slot index
     * @return this player
     */
    public TestPlayer activeSlot(int slot) {
        player.activeSlot = slot;
        return player;
    }

    /**
     * Moves a stack out of a slot and lets the server pick the destination, which is what a
     * shift-click does.
     *
     * @param fromSectionId source section
     * @param fromSlot source slot
     * @param quantity how many to move
     * @param moveType where the server should prefer to put it
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SmartMoveItemStack.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer smartMoveItem(int fromSectionId, int fromSlot, int quantity,
                                    SmartMove moveType) throws Exception {
        SmartMoveItemStack move = new SmartMoveItemStack();
        move.fromSectionId = fromSectionId;
        move.fromSlotId = fromSlot;
        move.quantity = quantity;
        move.moveType = SmartMoveType.fromValue(moveType.wireValue());
        return send(move);
    }

    /**
     * Runs a whole-section inventory operation, such as sorting or quick-stacking.
     *
     * @param inventorySectionId the section to act on
     * @param actionType which operation
     * @param actionData the operation's parameter, whose meaning depends on the type
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(InventoryAction.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer inventoryAction(int inventorySectionId, StackAction actionType,
                                      int actionData) throws Exception {
        InventoryAction action = new InventoryAction();
        action.inventorySectionId = inventorySectionId;
        action.inventoryActionType = InventoryActionType.fromValue(actionType.wireValue());
        action.actionData = (byte) actionData;
        return send(action);
    }

    /**
     * Discards an item straight from the creative menu.
     *
     * @param itemId the item
     * @param quantity how many
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(DropCreativeItem.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer dropCreativeItem(String itemId, int quantity) throws Exception {
        DropCreativeItem drop = new DropCreativeItem();
        drop.item = itemQuantity(itemId, quantity);
        return send(drop);
    }

    /**
     * Puts an item into a slot from the creative menu.
     *
     * @param inventorySectionId destination section
     * @param slot destination slot
     * @param itemId the item
     * @param quantity how many
     * @param override whether an occupied slot is replaced
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SetCreativeItem.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer setCreativeItem(int inventorySectionId, int slot, String itemId, int quantity,
                                      boolean override) throws Exception {
        SetCreativeItem set = new SetCreativeItem();
        set.inventorySectionId = inventorySectionId;
        set.slotId = slot;
        set.item = itemQuantity(itemId, quantity);
        set.override = override;
        return send(set);
    }

    /**
     * Takes an item from the creative menu and lets the server pick where it lands.
     *
     * @param itemId the item
     * @param quantity how many
     * @param moveType where the server should prefer to put it
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SmartGiveCreativeItem.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer smartGiveCreativeItem(String itemId, int quantity, SmartMove moveType)
            throws Exception {
        SmartGiveCreativeItem give = new SmartGiveCreativeItem();
        give.item = itemQuantity(itemId, quantity);
        give.moveType = SmartMoveType.fromValue(moveType.wireValue());
        return send(give);
    }

    /**
     * Switches the hotbar to the block set an item belongs to.
     *
     * @param itemId the item whose set is wanted
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SwitchHotbarBlockSet.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer switchHotbarBlockSet(String itemId) throws Exception {
        SwitchHotbarBlockSet switchSet = new SwitchHotbarBlockSet();
        switchSet.itemId = itemId;
        return send(switchSet);
    }

    /**
     * Asks the server to restore a saved hotbar row.
     *
     * @param inventoryRow which row
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(LoadHotbar.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer loadHotbar(int inventoryRow) throws Exception {
        return send(new LoadHotbar((byte) inventoryRow));
    }

    /**
     * Asks the server to store the current hotbar as a row.
     *
     * @param inventoryRow which row
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SaveHotbar.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer saveHotbar(int inventoryRow) throws Exception {
        return send(new SaveHotbar((byte) inventoryRow));
    }

    /**
     * Selects a place on the hotbar, which is a position the player sees rather than a protocol
     * address — the section is the player's own hotbar and is not a parameter.
     *
     * <p>Carries the same warning as {@link #selectSlot}: on its own, without an interaction to
     * justify it, the server disconnects the player. {@link #activeSlot(int)} is what most tests
     * want.
     *
     * @param hotbarSlot which place on the hotbar
     * @return this player
     * @throws Exception if the write fails
     */
    @SemanticAction
    @Sends(SetActiveSlot.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer selectHotbarSlot(int hotbarSlot) throws Exception {
        return selectSlot(HOTBAR_SECTION, hotbarSlot);
    }

    /**
     * Drops from the hotbar, which is where a player drops from without opening anything.
     *
     * @param hotbarSlot which place on the hotbar to drop from
     * @param quantity how many to drop
     * @return this player
     * @throws Exception if the write fails
     */
    @SemanticAction
    @Sends(DropItemStack.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer drop(int hotbarSlot, int quantity) throws Exception {
        return dropItem(HOTBAR_SECTION, hotbarSlot, quantity);
    }

    private TestPlayer send(Packet packet) throws Exception {
        player.send(packet);
        return player;
    }

    private static ItemQuantity itemQuantity(String itemId, int quantity) {
        ItemQuantity item = new ItemQuantity();
        item.itemId = itemId;
        item.quantity = quantity;
        return item;
    }
}
