package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;

/**
 * Assertions about one slot of one inventory section, reached from {@link InventoryAssert#slot}.
 *
 * <p>Whether the section is readable and what is in the slot come from the same observation,
 * because they are one question. A player the server has no entity for has no sections at all, and
 * a check that took them separately would report that as an empty slot.
 */
public final class SlotAssert {

    private final PlayerCheck check;
    private final int inventorySectionId;
    private final int slot;

    SlotAssert(PlayerCheck check, int inventorySectionId, int slot) {
        this.check = check;
        this.inventorySectionId = inventorySectionId;
        this.slot = slot;
    }

    /**
     * Asserts the slot holds the given item, waiting for it to.
     *
     * @param itemId the item's asset name, matched without regard to case
     * @return this
     */
    public SlotAssert holds(String itemId) {
        if (itemId == null) {
            throw new IllegalArgumentException("itemId is null");
        }
        check.expectInStore(this::observe,
            held -> exists(held) && itemId.equalsIgnoreCase(held.itemId()),
            "Expected " + at() + " to hold '" + itemId + "'.",
            this::describe);
        return this;
    }

    /**
     * Asserts the slot holds nothing, evaluated once and never waited on.
     *
     * <p>An emptiness, so waiting for it would pass on the first look while whatever is in there
     * was still about to be taken out. A slot the server cannot read is not empty and fails here:
     * an unreadable slot is an unanswered question, not an answer of "nothing".
     *
     * @return this
     */
    public SlotAssert isEmpty() {
        check.expectInStoreOnce(".isEmpty()", this::observe,
            held -> exists(held) && held.itemId() == null,
            "Expected " + at() + " to be empty.",
            this::describe);
        return this;
    }

    private Held observe() {
        InventoryComponent section = InventoryAssert.sectionOf(check, inventorySectionId);
        ItemContainer container = section == null ? null : section.getInventory();
        if (container == null) {
            return new Held(false, 0, null, 0);
        }
        short capacity = container.getCapacity();
        if (slot >= capacity) {
            return new Held(true, capacity, null, 0);
        }
        ItemStack stack = container.getItemStack((short) slot);
        return stack == null || stack.isEmpty()
            ? new Held(true, capacity, null, 0)
            : new Held(true, capacity, stack.getItemId(), stack.getQuantity());
    }

    private boolean exists(Held held) {
        return held.readable() && slot < held.capacity();
    }

    private String describe(Held held) {
        if (!held.readable()) {
            return "The server has no such section for this player.";
        }
        if (slot >= held.capacity()) {
            return "That section has only " + held.capacity() + " slots.";
        }
        return held.itemId() == null
            ? "It is empty."
            : "It holds '" + held.itemId() + "' x" + held.quantity() + ".";
    }

    private String at() {
        return "slot " + slot + " of inventory section " + inventorySectionId;
    }

    private record Held(boolean readable, int capacity, String itemId, int quantity) {
    }
}
