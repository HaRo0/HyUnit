package net.haro0.hytale.hyunit.calibration;

import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.checkerframework.checker.nullness.compatqual.NullableDecl;

import java.util.concurrent.CompletableFuture;

/**
 * {@code /hyunit} — the root of everything this plugin puts in a player's hands.
 *
 * <p>{@code /hyunit calibrate <name>} records what the caller's client sends;
 * {@code /hyunit start} releases a test waiting at {@link IngameStart}. One prefix rather than two
 * loose verbs, so what belongs to HyUnit is obvious in a command list and nothing generic like
 * {@code /start} is claimed from the game.
 */
public class HyUnitCommand extends AbstractCommand {

    public HyUnitCommand() {
        super("hyunit", "HyUnit's in-game commands.");
        addSubCommand(new CalibrateCommand());
        addSubCommand(new StartCommand());
    }

    @NullableDecl
    @Override
    protected CompletableFuture<Void> execute(@NonNullDecl CommandContext context) {
        CalibrationReport.announce("usage: /hyunit calibrate <name>, or /hyunit start");
        return null;
    }
}
