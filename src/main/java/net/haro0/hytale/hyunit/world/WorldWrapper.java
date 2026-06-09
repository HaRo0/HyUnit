package net.haro0.hytale.hyunit.world;

import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.SneakyThrows;

import java.lang.reflect.Field;

@Getter
public class WorldWrapper {

    private final static Field tickerField;

    private final World world;
    private final WorldTicker ticker;

    static {
        try {
            tickerField = World.class.getField("worldTicker");
        } catch (NoSuchFieldException e) {
            throw new RuntimeException(e);
        }
    }

    @SneakyThrows
    public WorldWrapper(World world){
        this.world =world;
        ticker=(WorldTicker) tickerField.get(world);
    }

    public void speedup(int ticks, float dtPerTick){
        ticker.stepTicks(ticks);
    }
}
