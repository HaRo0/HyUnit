package net.haro0.hytale.hyunit.commands;

import com.hypixel.hytale.server.core.command.system.basecommands.AbstractCommandCollection;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;

public class HyUnitCommand extends AbstractCommandCollection {
    public HyUnitCommand() {
        super("hyunit","");
        addSubCommand(new Speedup());
    }
}
