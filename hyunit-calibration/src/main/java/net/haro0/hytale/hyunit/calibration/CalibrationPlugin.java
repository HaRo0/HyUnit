package net.haro0.hytale.hyunit.calibration;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;

/**
 * Registers the {@code /hyunit} command tree. Loading this plugin is all that is needed to record a
 * real client from inside the game, rather than reading it back out of the console, and to release
 * a test waiting for someone to say go.
 */
public class CalibrationPlugin extends JavaPlugin {

    /**
     * @param init plugin initialisation handed over by the server
     */
    public CalibrationPlugin(JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        getCommandRegistry().registerCommand(new HyUnitCommand());
    }
}
