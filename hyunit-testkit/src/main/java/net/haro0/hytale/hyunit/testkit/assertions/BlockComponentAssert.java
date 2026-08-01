package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

import java.util.function.Predicate;

/**
 * Assertions about one component of a block entity, reached from
 * {@link BlockEntityAssert#component}.
 *
 * @param <T> the component type being read
 */
public final class BlockComponentAssert<T extends Component<ChunkStore>> {

    private final WorldCheck check;
    private final int x;
    private final int y;
    private final int z;
    private final ComponentType<ChunkStore, T> type;

    BlockComponentAssert(WorldCheck check, int x, int y, int z, ComponentType<ChunkStore, T> type) {
        this.check = check;
        this.x = x;
        this.y = y;
        this.z = z;
        this.type = type;
    }

    /**
     * Asserts the component is there and the condition accepts it, waiting for both.
     *
     * <p>The component handed to {@code condition} is the store's own instance, read on the world
     * thread. Read it; mutating it changes the world the assertion is describing.
     *
     * @param condition what the component must satisfy
     * @return this
     */
    public BlockComponentAssert<T> satisfies(Predicate<T> condition) {
        if (condition == null) {
            throw new IllegalArgumentException("condition is null");
        }
        check.expect(this::observe,
            component -> component != null && condition.test(component),
            "Expected the block entity at " + at() + " to carry a " + type + " satisfying the"
                + " condition.",
            component -> component == null
                ? "There is no such component there."
                : "The condition rejected " + component + ".");
        return this;
    }

    private T observe() {
        return check.world().blockComponent(x, y, z, type);
    }

    private String at() {
        return "(" + x + ", " + y + ", " + z + ")";
    }
}
