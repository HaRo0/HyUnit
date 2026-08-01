package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;

/**
 * Assertions about the block entity at one position, reached from
 * {@link WorldAssert#blockEntity}.
 *
 * <p>A block entity is the component-carrying half of a block — the chest's contents rather than
 * the chest's shape — so a block being present says nothing about whether one exists here.
 */
public final class BlockEntityAssert {

    private final WorldCheck check;
    private final int x;
    private final int y;
    private final int z;

    BlockEntityAssert(WorldCheck check, int x, int y, int z) {
        this.check = check;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /**
     * Asserts a block entity is there, waiting for one to appear.
     *
     * @return this
     */
    public BlockEntityAssert exists() {
        check.expect(this::observe, present -> present,
            "Expected a block entity at " + at() + ".",
            present -> "There is none.");
        return this;
    }

    /**
     * Asserts no block entity is there, evaluated once and never waited on.
     *
     * @return this
     */
    public BlockEntityAssert absent() {
        check.expectOnce(".absent()", this::observe, present -> !present,
            "Expected no block entity at " + at() + ".",
            present -> "There is one.");
        return this;
    }

    /**
     * Narrows to one component of the block entity there.
     *
     * @param <T> the component type
     * @param type the component type to read
     * @return assertions about that component
     */
    public <T extends Component<ChunkStore>> BlockComponentAssert<T> component(
        ComponentType<ChunkStore, T> type) {
        if (type == null) {
            throw new IllegalArgumentException("type is null");
        }
        return new BlockComponentAssert<>(check, x, y, z, type);
    }

    private Boolean observe() {
        return check.world().hasBlockEntity(x, y, z);
    }

    private String at() {
        return "(" + x + ", " + y + ", " + z + ")";
    }
}
