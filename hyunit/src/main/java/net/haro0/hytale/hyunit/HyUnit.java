package net.haro0.hytale.hyunit;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import lombok.SneakyThrows;
import net.haro0.hytale.hyunit.commands.HyUnitCommand;

public class HyUnit extends JavaPlugin {

    public HyUnit(JavaPluginInit init) {

        super(init);
    }

    @Override
    @SneakyThrows
    protected void setup() {
        getCommandRegistry().registerCommand(new HyUnitCommand());
    }

}