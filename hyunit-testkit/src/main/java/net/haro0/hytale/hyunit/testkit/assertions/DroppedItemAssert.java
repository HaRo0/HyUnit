package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.item.ItemComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Assertions about items lying on the ground, reached from {@link WorldAssert#itemDropped}.
 *
 * <p>A dropped item is an entity carrying an {@code ItemComponent}, so this is the entity scan of
 * {@link EntityAssert} with the item's own vocabulary on top: {@link #near} and
 * {@link #withQuantity} narrow what counts, {@link #exists} and {@link #absent} assert. Narrowing
 * on its own asserts nothing.
 *
 * <p>The scan is sequential and proximity is a linear pass over every dropped item in the world,
 * with no spatial index behind it.
 */
public final class DroppedItemAssert {

    private static final int SAMPLES = 5;

    private final WorldCheck check;
    private final String itemId;
    private double nearX;
    private double nearY;
    private double nearZ;
    private double radius;
    private boolean nearSet;
    private int quantity;
    private boolean quantitySet;

    DroppedItemAssert(WorldCheck check, String itemId) {
        this.check = check;
        this.itemId = itemId;
    }

    /**
     * Counts only drops within {@code radius} of a point.
     *
     * @param x the centre's x
     * @param y the centre's y
     * @param z the centre's z
     * @param radius how far from the centre still counts
     * @return this
     */
    public DroppedItemAssert near(double x, double y, double z, double radius) {
        if (radius <= 0) {
            throw new IllegalArgumentException("near(..., " + radius + ") is not a radius.");
        }
        this.nearX = x;
        this.nearY = y;
        this.nearZ = z;
        this.radius = radius;
        this.nearSet = true;
        return this;
    }

    /**
     * Counts only drops holding exactly this many.
     *
     * <p>A stack of five and five stacks of one are different worlds, and this distinguishes them:
     * it is the size of one stack, not a total across drops.
     *
     * @param stackSize how many the stack must hold
     * @return this
     */
    public DroppedItemAssert withQuantity(int stackSize) {
        if (stackSize <= 0) {
            throw new IllegalArgumentException("withQuantity(" + stackSize + ") is not a stack"
                + " size. To assert nothing was dropped, use .absent().");
        }
        this.quantity = stackSize;
        this.quantitySet = true;
        return this;
    }

    /**
     * Asserts at least one such drop is on the ground, waiting for one to appear.
     *
     * @return this
     */
    public DroppedItemAssert exists() {
        check.expect(this::observe, matches -> matches.count() > 0,
            "Expected " + narrowing() + ".", DroppedItemAssert::describe);
        return this;
    }

    /**
     * Asserts no such drop is on the ground, evaluated once and never waited on.
     *
     * @return this
     */
    public DroppedItemAssert absent() {
        check.expectOnce(".absent()", this::observe, matches -> matches.count() == 0,
            "Expected no " + narrowing() + ".", DroppedItemAssert::describe);
        return this;
    }

    private Matches observe() {
        Store<EntityStore> store = check.world().raw().getEntityStore().getStore();
        int[] found = {0};
        List<String> samples = new ArrayList<>();

        // The command buffer is the engine's, handed to every forEachChunk consumer and consumed
        // when the scan returns. Nothing here writes to it, so it is flushed empty.
        BiConsumer<ArchetypeChunk<EntityStore>, CommandBuffer<EntityStore>> scan =
            (chunk, buffer) -> {
                for (int index = 0; index < chunk.size(); index++) {
                    ItemComponent item = chunk.getComponent(index, ItemComponent.getComponentType());
                    if (item == null) {
                        continue;
                    }
                    ItemStack stack = item.getItemStack();
                    if (stack == null || !stack.getItemId().equalsIgnoreCase(itemId)) {
                        continue;
                    }
                    if (quantitySet && stack.getQuantity() != quantity) {
                        continue;
                    }
                    TransformComponent transform =
                        chunk.getComponent(index, TransformComponent.getComponentType());
                    if (nearSet && !isNear(transform)) {
                        continue;
                    }
                    found[0]++;
                    if (samples.size() < SAMPLES) {
                        samples.add(describe(stack, transform));
                    }
                }
            };

        store.forEachChunk(ItemComponent.getComponentType(), scan);
        return new Matches(found[0], List.copyOf(samples));
    }

    private boolean isNear(TransformComponent transform) {
        if (transform == null) {
            return false;
        }
        Vector3d position = transform.getPosition();
        return position.distanceSquared(nearX, nearY, nearZ) <= radius * radius;
    }

    private String narrowing() {
        StringBuilder text = new StringBuilder("a dropped '").append(itemId).append('\'');
        if (quantitySet) {
            text.append(" holding ").append(quantity);
        }
        if (nearSet) {
            text.append(" within ").append(radius).append(" of (").append(nearX).append(", ")
                .append(nearY).append(", ").append(nearZ).append(')');
        }
        return text.toString();
    }

    private static String describe(Matches matches) {
        if (matches.count() == 0) {
            return "There is none.";
        }
        return "There are " + matches.count() + ": " + String.join(", ", matches.samples())
            + (matches.count() > matches.samples().size() ? " and more." : ".");
    }

    private static String describe(ItemStack stack, TransformComponent transform) {
        String where = transform == null
            ? "nowhere in particular"
            : "(" + transform.getPosition().x() + ", " + transform.getPosition().y() + ", "
                + transform.getPosition().z() + ")";
        return "'" + stack.getItemId() + "' x" + stack.getQuantity() + " at " + where;
    }

    private record Matches(int count, List<String> samples) {
    }
}
