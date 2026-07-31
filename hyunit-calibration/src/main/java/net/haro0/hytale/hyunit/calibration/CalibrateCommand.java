package net.haro0.hytale.hyunit.calibration;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.checkerframework.checker.nullness.compatqual.NullableDecl;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * {@code /hyunit calibrate <name>} — records everything the caller's client sends for a while, then
 * writes it to {@code <name>.txt}.
 *
 * <p>The recording is not filtered by packet type. Which packets make up an action is exactly what
 * a calibration is meant to reveal, so naming the action and capturing the lot is more useful than
 * guessing a filter: {@code /hyunit calibrate breaking-a-block}, break one, and the file holds the
 * whole exchange in order.
 */
public class CalibrateCommand extends AbstractCommand {

    private static final int SECONDS = 60;

    private final RequiredArg<String> nameArg =
        withRequiredArg("name", "What is being calibrated, used as the file name.", ArgTypes.STRING);

    public CalibrateCommand() {
        super("calibrate", "Records what your client sends, for building a simulated player.");
    }

    @NullableDecl
    @Override
    protected CompletableFuture<Void> execute(@NonNullDecl CommandContext context) {
        UUID caller = uuidOf(context);
        if (caller == null) {
            CalibrationReport.announce("only a player can start a calibration.");
            return null;
        }

        String name = context.get(nameArg);
        Capture.start(name, caller, SECONDS);
        CalibrationReport.announce("recording '" + name + "' for " + SECONDS
            + "s — do the thing you want captured now.");
        return null;
    }

    private static UUID uuidOf(CommandContext context) {
        if (!context.isPlayer()) {
            return null;
        }
        Ref<EntityStore> ref = context.senderAsPlayerRef();
        PlayerRef playerRef = ref.getStore().getComponent(ref, PlayerRef.getComponentType());
        return playerRef == null ? null : playerRef.getUuid();
    }
}
