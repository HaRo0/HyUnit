package net.haro0.hytale.hyunit.calibration;

import com.hypixel.hytale.server.core.command.system.basecommands.AbstractCommandCollection;

/** {@code /calibrate <what>} — each subcommand records one thing and writes it to its own file. */
public class CalibrateCommand extends AbstractCommandCollection {

    public CalibrateCommand() {
        super("calibrate", "");
        addSubCommand(new CalibrateMovement());
    }
}
