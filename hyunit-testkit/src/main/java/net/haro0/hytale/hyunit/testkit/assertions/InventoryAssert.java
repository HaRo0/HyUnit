package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

/**
 * Assertions about what the server has in a player's inventory, reached from
 * {@link PlayerAssert#inventory()}.
 *
 * <p>Read from the entity store, so on a frozen world nothing drains the read and
 * {@link PlayerAssert#stepping} is what makes these answerable.
 *
 * <p>{@link #contains} counts across every built-in section the player has — hotbar, storage,
 * armour, utility, tools and backpack — because "the player has three of these" is a question about
 * the player and not about where the server chose to put them. {@link #slot} is the one that cares
 * where.
 */
public final class InventoryAssert {

    private static final int[] SECTIONS = {
        InventoryComponent.HOTBAR_SECTION_ID,
        InventoryComponent.STORAGE_SECTION_ID,
        InventoryComponent.ARMOR_SECTION_ID,
        InventoryComponent.UTILITY_SECTION_ID,
        InventoryComponent.TOOLS_SECTION_ID,
        InventoryComponent.BACKPACK_SECTION_ID,
    };

    private final PlayerCheck check;

    InventoryAssert(PlayerCheck check) {
        this.check = check;
    }

    /**
     * Asserts the player holds at least this many of an item, waiting for them to.
     *
     * <p>At least, not exactly: a server that grants a stack and then tops it up would fail an
     * equality on the first observation and pass on the second, and which one a test saw would
     * depend on the scheduler.
     *
     * @param itemId the item's asset name, matched without regard to case
     * @param quantity how many the player must hold, which cannot be zero
     * @return this
     */
    public InventoryAssert contains(String itemId, int quantity) {
        if (itemId == null) {
            throw new IllegalArgumentException("itemId is null");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("contains('" + itemId + "', " + quantity + ") is not"
                + " a quantity. To assert an item is absent, assert the slots it would be in are"
                + " empty.");
        }
        check.expectInStore(() -> observe(itemId), held -> held.present() && held.count() >= quantity,
            "Expected the player to hold at least " + quantity + " x '" + itemId + "'.",
            InventoryAssert::describe);
        return this;
    }

    /**
     * Narrows to one slot of one section.
     *
     * @param inventorySectionId the section, from the {@code *_SECTION} constants on the inventory
     *     facade, which are negative
     * @param slot the slot's index within that section
     * @return assertions about that slot
     */
    public SlotAssert slot(int inventorySectionId, int slot) {
        if (InventoryComponent.getComponentTypeById(inventorySectionId) == null) {
            throw new IllegalArgumentException("There is no built-in inventory section with id "
                + inventorySectionId + ". Section ids are negative and come from the *_SECTION"
                + " constants on the inventory facade; a non-negative id is a window, which is not"
                + " part of the player's own inventory.");
        }
        if (slot < 0) {
            throw new IllegalArgumentException("slot(" + inventorySectionId + ", " + slot + ") is"
                + " not a slot index.");
        }
        return new SlotAssert(check, inventorySectionId, slot);
    }

    /** The player's live section component, or null if they have no entity or no such section. */
    static InventoryComponent sectionOf(PlayerCheck check, int inventorySectionId) {
        ComponentType<EntityStore, ? extends InventoryComponent> type =
            InventoryComponent.getComponentTypeById(inventorySectionId);
        return type == null ? null : check.componentOf(type);
    }

    private Held observe(String itemId) {
        if (!check.player().onServer().joined()) {
            return new Held(false, 0);
        }
        int total = 0;
        for (int sectionId : SECTIONS) {
            InventoryComponent section = sectionOf(check, sectionId);
            ItemContainer container = section == null ? null : section.getInventory();
            if (container == null) {
                continue;
            }
            short capacity = container.getCapacity();
            for (short slot = 0; slot < capacity; slot++) {
                ItemStack stack = container.getItemStack(slot);
                if (stack != null && !stack.isEmpty() && stack.getItemId().equalsIgnoreCase(itemId)) {
                    total += stack.getQuantity();
                }
            }
        }
        return new Held(true, total);
    }

    private static String describe(Held held) {
        if (!held.present()) {
            return "The server has no entity for them, so it holds no inventory for them either.";
        }
        return held.count() == 0 ? "They hold none." : "They hold " + held.count() + ".";
    }

    private record Held(boolean present, int count) {
    }
}
