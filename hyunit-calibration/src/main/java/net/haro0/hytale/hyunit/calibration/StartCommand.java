package net.haro0.hytale.hyunit.calibration;

import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.checkerframework.checker.nullness.compatqual.NullableDecl;

import java.util.concurrent.CompletableFuture;

/**
 * {@code /hyunit start} — lets a test that is set up and waiting proceed.
 *
 * <p>Run when the world is arranged the way you want to watch it: the test has booted the server
 * and done its setup, and is holding at {@link IngameStart} for exactly this. Each call releases
 * one waiting test, so a gated run is stepped through one command at a time.
 *
 * <p>Harmless when nothing is waiting — the signal is kept for the next test to reach the gate.
 */
public class StartCommand extends AbstractCommand {

    public StartCommand() {
        super("start", "Starts a test that is waiting for you.");
    }

    @NullableDecl
    @Override
    protected CompletableFuture<Void> execute(@NonNullDecl CommandContext context) {
        IngameStart.signal();
        CalibrationReport.announce(IngameStart.requested()
            ? "started."
            : "started, but no test asked to wait — set hyunit.awaitIngameStart.");
        return null;
    }
}
