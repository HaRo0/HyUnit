package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import java.util.function.Predicate;

/**
 * Assertions about one component of a player's entity, reached from {@link PlayerAssert#component}.
 *
 * @param <T> the component type being read
 */
public final class PlayerComponentAssert<T extends Component<EntityStore>> {

    private final PlayerCheck check;
    private final ComponentType<EntityStore, T> type;

    PlayerComponentAssert(PlayerCheck check, ComponentType<EntityStore, T> type) {
        this.check = check;
        this.type = type;
    }

    /**
     * Asserts the component is there and the condition accepts it, waiting for both.
     *
     * <p>The component handed to {@code condition} is the store's own instance, read on the world
     * thread. Read it; mutating it changes the player the assertion is describing.
     *
     * @param condition what the component must satisfy
     * @return this
     */
    public PlayerComponentAssert<T> satisfies(Predicate<T> condition) {
        if (condition == null) {
            throw new IllegalArgumentException("condition is null");
        }
        check.expectInStore(this::observe,
            component -> component != null && condition.test(component),
            "Expected the player to carry a " + type + " satisfying the condition.",
            component -> component == null
                ? "They have no such component, or no entity at all."
                : "The condition rejected " + component + ".");
        return this;
    }

    private T observe() {
        return check.componentOf(type);
    }
}
