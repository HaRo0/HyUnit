package net.haro0.hytale.hyunit.world;

import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;

import java.lang.reflect.Field;

/**
 * Resolves the {@link WorldTicker} that {@code WorldTransformer} injects into each
 * {@link World}.
 *
 * <p>The field is added at class-load time, so the compile-time {@code World} type does not
 * declare it and it has to be read reflectively. Resolution happens per call rather than once
 * in a static initialiser, so a missing transform surfaces as an actionable error at the point
 * of use instead of an {@code ExceptionInInitializerError} at some arbitrary first touch.
 */
public final class WorldTickers {

    private WorldTickers() {
    }

    public static WorldTicker of(World world) {
        if (world == null) {
            throw new IllegalArgumentException("world is null");
        }
        Field field;
        try {
            field = world.getClass().getField("worldTicker");
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException("World has no 'worldTicker' field. The HyUnit"
                + " transformer did not run in this JVM: register it as an early plugin, or"
                + " install the agent before any server class loads.", e);
        }
        try {
            WorldTicker ticker = (WorldTicker) field.get(world);
            if (ticker == null) {
                throw new IllegalStateException("World has a 'worldTicker' field but it is null.");
            }
            return ticker;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Could not read 'worldTicker' from " + world, e);
        }
    }
}
