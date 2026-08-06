package net.haro0.hytale.hyunit.calibration;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.Message;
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
 * {@code /hyunit calibrate <name>} — starts recording everything the caller's client sends, and
 * running it again with the same name stops and writes {@code <name>.txt}.
 *
 * <p>A toggle rather than a timer. How long an action takes is not something the person performing
 * it should have to predict in advance, and a window that expired mid-action produced a capture
 * certifying half of one — which is worse than no capture, because the file's existence is what
 * retires the {@code @Uncalibrated} markers for that area.
 *
 * <p>The recording is not filtered by packet type. Which packets make up an action is exactly what
 * a calibration is meant to reveal, so naming the action and capturing the lot is more useful than
 * guessing a filter: {@code /hyunit calibrate interaction}, break some blocks,
 * {@code /hyunit calibrate interaction} again, and the file holds the whole exchange in order.
 *
 * <p>Replies in chat as well as on the console. The console is where this used to speak, and a
 * server started in the background has none a player can see — which matters far more for a toggle
 * than it did for a timer, since knowing whether you are recording is the whole state.
 */
public class CalibrateCommand extends AbstractCommand {

    private final RequiredArg<String> nameArg =
        withRequiredArg("name", "What is being calibrated, used as the file name.", ArgTypes.STRING);

    public CalibrateCommand() {
        super("calibrate", "Starts recording what your client sends; run again to stop.");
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
        String running = Capture.recording();

        if (running == null) {
            Capture.start(name, caller);
            reply(context, "recording '" + name + "' — do the thing you want captured, then run"
                + " /hyunit calibrate " + name + " again to stop and write it.");
            return null;
        }
        if (running.equals(name)) {
            Capture.stop();
            reply(context, "stopped '" + name + "' and wrote it. The path is on the server console.");
            return null;
        }
        // Deliberately not "stop that one and start this one". A mistyped name would then end a
        // recording silently, and the whole point of the toggle is that the caller decides when an
        // action is over.
        reply(context, "'" + running + "' is still recording. Run /hyunit calibrate " + running
            + " to stop it before starting '" + name + "'.");
        return null;
    }

    private static void reply(CommandContext context, String message) {
        CalibrationReport.announce(message);
        context.sendMessage(Message.raw("[HyUnit] " + message));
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
