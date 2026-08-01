package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Assertions about the entities a world holds, reached from {@link WorldAssert#entity()}.
 *
 * <p>{@link #withComponent} and {@link #near} narrow what counts; {@link #exists},
 * {@link #count} and {@link #absent} are the assertions. Narrowing on its own asserts nothing.
 *
 * <p>The scan is sequential, over {@code Store.forEachChunk}, and never
 * {@code forEachEntityParallel}: that one runs the caller's lambda on parallel workers, where
 * collecting matches into a list is a data race and the order they arrive in is whatever the
 * scheduler chose. Proximity is a plain linear scan over every entity the query admits, with no
 * spatial index behind it, so a {@link #near} over a world full of entities costs what that
 * implies.
 */
public final class EntityAssert {

    private static final int SAMPLES = 5;

    private final WorldCheck check;
    private final List<ComponentType<EntityStore, ?>> required = new ArrayList<>();
    private double nearX;
    private double nearY;
    private double nearZ;
    private double radius;
    private boolean nearSet;

    EntityAssert(WorldCheck check) {
        this.check = check;
    }

    /**
     * Counts only entities carrying this component. May be called more than once to require
     * several.
     *
     * @param type the component an entity must carry to count
     * @return this
     */
    public EntityAssert withComponent(ComponentType<EntityStore, ?> type) {
        if (type == null) {
            throw new IllegalArgumentException("type is null");
        }
        required.add(type);
        return this;
    }

    /**
     * Counts only entities within {@code radius} of a point.
     *
     * @param x the centre's x
     * @param y the centre's y
     * @param z the centre's z
     * @param radius how far from the centre still counts
     * @return this
     */
    public EntityAssert near(double x, double y, double z, double radius) {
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
     * Asserts at least one such entity exists, waiting for one to appear.
     *
     * @return this
     */
    public EntityAssert exists() {
        check.expect(this::observe, matches -> matches.count() > 0,
            "Expected at least one entity " + narrowing() + ".", EntityAssert::describe);
        return this;
    }

    /**
     * Asserts exactly this many such entities exist, waiting for the count to reach it.
     *
     * @param expected how many there must be, which cannot be zero
     * @return this
     */
    public EntityAssert count(int expected) {
        if (expected == 0) {
            throw new IllegalArgumentException("count(0) is an absence wearing an equality, and"
                + " waiting for it would pass on the first look while the entity was still about"
                + " to spawn. Use .absent().");
        }
        if (expected < 0) {
            throw new IllegalArgumentException("count(" + expected + ") is not a count.");
        }
        check.expect(this::observe, matches -> matches.count() == expected,
            "Expected exactly " + expected + " entities " + narrowing() + ".",
            EntityAssert::describe);
        return this;
    }

    /**
     * Asserts no such entity exists, evaluated once and never waited on.
     *
     * @return this
     */
    public EntityAssert absent() {
        check.expectOnce(".absent()", this::observe, matches -> matches.count() == 0,
            "Expected no entity " + narrowing() + ".", EntityAssert::describe);
        return this;
    }

    private Matches observe() {
        Store<EntityStore> store = check.world().raw().getEntityStore().getStore();
        int[] found = {0};
        List<String> samples = new ArrayList<>();

        BiConsumer<ArchetypeChunk<EntityStore>, CommandBuffer<EntityStore>> scan =
            (chunk, buffer) -> {
                for (ComponentType<EntityStore, ?> type : required) {
                    if (!chunk.getArchetype().contains(type)) {
                        return;
                    }
                }
                for (int index = 0; index < chunk.size(); index++) {
                    TransformComponent transform =
                        chunk.getComponent(index, TransformComponent.getComponentType());
                    if (nearSet && !isNear(transform)) {
                        continue;
                    }
                    found[0]++;
                    if (samples.size() < SAMPLES) {
                        samples.add(position(transform));
                    }
                }
            };

        if (required.isEmpty()) {
            store.forEachChunk(scan);
        } else {
            Query<EntityStore> query = required.get(0);
            store.forEachChunk(query, scan);
        }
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
        StringBuilder text = new StringBuilder();
        for (ComponentType<EntityStore, ?> type : required) {
            text.append(text.isEmpty() ? "carrying " : " and ").append(type);
        }
        if (nearSet) {
            text.append(text.isEmpty() ? "within " : ", within ").append(radius)
                .append(" of (").append(nearX).append(", ").append(nearY).append(", ")
                .append(nearZ).append(')');
        }
        return text.isEmpty() ? "in the world" : text.toString();
    }

    private static String describe(Matches matches) {
        if (matches.count() == 0) {
            return "There are none.";
        }
        return "There are " + matches.count() + ", at " + String.join(", ", matches.samples())
            + (matches.count() > matches.samples().size() ? " and elsewhere." : ".");
    }

    private static String position(TransformComponent transform) {
        if (transform == null) {
            return "an unplaced entity";
        }
        Vector3d at = transform.getPosition();
        return "(" + at.x() + ", " + at.y() + ", " + at.z() + ")";
    }

    private record Matches(int count, List<String> samples) {
    }
}
