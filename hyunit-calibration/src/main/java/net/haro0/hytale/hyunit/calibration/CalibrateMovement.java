package net.haro0.hytale.hyunit.calibration;

import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.protocol.packets.player.ClientMovement;
import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.io.adapter.PacketAdapters;
import com.hypixel.hytale.server.core.io.adapter.PlayerPacketWatcher;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.checkerframework.checker.nullness.compatqual.NullableDecl;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * {@code /calibrate movement [seconds]} — records the {@code ClientMovement} packets the caller's
 * client sends, then writes them to {@code movement.txt}.
 *
 * <p>Move around for the duration: walk, run, sprint, turn, jump. What matters for matching a
 * simulated player is how often packets arrive, which fields are populated, and which state flags
 * accompany each gait.
 */
public class CalibrateMovement extends AbstractCommand {

    private static final int DEFAULT_SECONDS = 60;

    private final AtomicBoolean recording = new AtomicBoolean();

    protected CalibrateMovement() {
        super("movement", "");
    }

    @NullableDecl
    @Override
    protected CompletableFuture<Void> execute(@NonNullDecl CommandContext context) {
        if (!recording.compareAndSet(false, true)) {
            CalibrationReport.announce("movement calibration is already running.");
            return null;
        }

        int seconds = DEFAULT_SECONDS;
        List<Sample> samples = Collections.synchronizedList(new ArrayList<>());
        long start = System.nanoTime();

        PacketAdapters.registerInbound((PlayerPacketWatcher) (player, packet) -> {
            if (recording.get() && packet instanceof ClientMovement movement) {
                samples.add(new Sample(System.nanoTime(), new ClientMovement(movement)));
            }
        });

        CalibrationReport.announce("recording movement for " + seconds + "s — move around now.");

        Thread finish = new Thread(() -> {
            try {
                Thread.sleep(seconds * 1000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            recording.set(false);
            CalibrationReport.write("movement", render(samples, start));
        }, "hyunit-calibrate-movement");
        finish.setDaemon(true);
        finish.start();

        return null;
    }

    private record Sample(long nanos, ClientMovement packet) {
    }

    private static String render(List<Sample> samples, long start) {
        List<Sample> copy;
        synchronized (samples) {
            copy = new ArrayList<>(samples);
        }
        StringBuilder report = new StringBuilder();
        report.append("interval  abs=absolutePosition rel=relativePosition(raw) wish=wishMovement")
            .append(" vel=velocity yaw/pitch=orientation(raw) states\n\n");

        if (copy.isEmpty()) {
            return report.append("No movement packets were recorded.\n").toString();
        }

        List<Double> intervals = new ArrayList<>();
        int withAbsolute = 0;
        int withRelative = 0;
        int withWish = 0;
        for (int i = 0; i < copy.size(); i++) {
            ClientMovement m = copy.get(i).packet();
            double since = i == 0 ? 0.0 : (copy.get(i).nanos() - copy.get(i - 1).nanos()) / 1_000_000.0;
            if (i > 0) {
                intervals.add(since);
            }
            if (m.absolutePosition != null) {
                withAbsolute++;
            }
            if (m.relativePosition != null) {
                withRelative++;
            }
            if (m.wishMovement != null) {
                withWish++;
            }
            report.append(String.format("%6.1fms  %s%n", since, describe(m)));
        }

        double seconds = (copy.get(copy.size() - 1).nanos() - start) / 1_000_000_000.0;
        intervals.sort(Double::compareTo);

        report.append("\n=================================== summary\n");
        report.append(String.format(" packets          : %d over %.1fs (%.1f/s)%n",
            copy.size(), seconds, seconds <= 0 ? 0 : copy.size() / seconds));
        if (!intervals.isEmpty()) {
            report.append(String.format(" interval ms      : min %.1f  median %.1f  max %.1f%n",
                intervals.get(0), intervals.get(intervals.size() / 2),
                intervals.get(intervals.size() - 1)));
        }
        report.append(String.format(" absolutePosition : %d of %d packets%n", withAbsolute, copy.size()));
        report.append(String.format(" relativePosition : %d of %d packets%n", withRelative, copy.size()));
        report.append(String.format(" wishMovement     : %d of %d packets%n", withWish, copy.size()));
        report.append("\nyaw/pitch are raw wire values: around +-3.14 means radians,"
            + " around +-180 means degrees.\n");
        return report.toString();
    }

    private static String describe(ClientMovement m) {
        return String.format("abs=%s rel=%s wish=%s vel=%s yaw=%s pitch=%s [%s]",
            m.absolutePosition == null ? "-"
                : String.format("(%.2f,%.2f,%.2f)", m.absolutePosition.x, m.absolutePosition.y,
                    m.absolutePosition.z),
            m.relativePosition == null ? "-"
                : String.format("(%d,%d,%d)", m.relativePosition.x, m.relativePosition.y,
                    m.relativePosition.z),
            m.wishMovement == null ? "-"
                : String.format("(%.2f,%.2f,%.2f)", m.wishMovement.x, m.wishMovement.y,
                    m.wishMovement.z),
            m.velocity == null ? "-"
                : String.format("(%.2f,%.2f,%.2f)", m.velocity.x, m.velocity.y, m.velocity.z),
            m.bodyOrientation == null ? "-" : String.format("%.3f", m.bodyOrientation.yaw),
            m.bodyOrientation == null ? "-" : String.format("%.3f", m.bodyOrientation.pitch),
            statesOf(m.movementStates));
    }

    /** Lists whichever state flags are set, without hard-coding the field names. */
    private static String statesOf(MovementStates states) {
        if (states == null) {
            return "-";
        }
        StringBuilder set = new StringBuilder();
        for (Field field : MovementStates.class.getFields()) {
            if (field.getType() != boolean.class) {
                continue;
            }
            try {
                if (field.getBoolean(states)) {
                    set.append(set.isEmpty() ? "" : "+").append(field.getName());
                }
            } catch (IllegalAccessException ignored) {
                // Not readable on this build; the remaining flags are still worth reporting.
            }
        }
        return set.isEmpty() ? "-" : set.toString();
    }
}
