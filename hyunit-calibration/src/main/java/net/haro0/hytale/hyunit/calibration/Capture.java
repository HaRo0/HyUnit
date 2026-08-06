package net.haro0.hytale.hyunit.calibration;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.server.core.io.adapter.PacketAdapters;
import com.hypixel.hytale.server.core.io.adapter.PacketFilter;
import com.hypixel.hytale.server.core.io.adapter.PlayerPacketWatcher;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Records the packets flowing to and from one player, and renders them as a calibration report.
 *
 * <p>Both directions are captured because a mock needs both halves: what a client sends is what it
 * has to reproduce, and what the server sends back is what it has to expect and answer. The report
 * shows which packets appear, how often, and which fields are actually populated — a field that is
 * never set in a capture is one the mock should leave null.
 *
 * <p>A capture belongs to an <em>area</em> and carries its own name within it, because one area
 * usually takes several recordings: {@code interaction} is not one action but breaking, placing and
 * attacking, and a single file would either mix them or cover one of them.
 */
public final class Capture {

    private static final String TO_SERVER = "C>S";
    private static final String TO_CLIENT = "S>C";

    private static final Object LOCK = new Object();

    private static Capture active;

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(Capture::stop, "hyunit-calibrate-flush"));
    }

    private final String area;
    private final String name;
    private final UUID player;

    private final StringBuilder log = new StringBuilder();

    private final Map<String, Map<String, Integer>> populated =
        Collections.synchronizedMap(new LinkedHashMap<>());
    private final Map<String, Integer> totals = Collections.synchronizedMap(new TreeMap<>());
    private final Map<String, Long> lastSeen = new LinkedHashMap<>();
    private final Map<String, List<Double>> gaps = new TreeMap<>();
    private final long start = System.nanoTime();

    private long lastNanos = System.nanoTime();
    private int count;

    private volatile PacketFilter inbound;
    private volatile PacketFilter outbound;
    private volatile boolean recording = true;

    private Capture(String area, String name, UUID player) {
        this.area = area;
        this.name = name;
        this.player = player;
    }

    /**
     * What is being recorded right now, as {@code area/name}, or null if nothing is.
     *
     * @return the active capture's area and name, or null
     */
    public static String recording() {
        synchronized (LOCK) {
            return active == null ? null : active.area + "/" + active.name;
        }
    }

    /**
     * Starts recording both directions until {@link #stop()} is called.
     *
     * <p>Open-ended rather than timed: how long an action takes is not something the person
     * performing it should have to predict, and a fixed window that expired mid-action produced a
     * capture certifying half of one.
     *
     * @param area the calibration area, which is the directory the capture lands in
     * @param name what within that area is being recorded, used as the file name
     * @param player the player whose traffic to record
     * @throws IllegalStateException if a capture is already running
     */
    public static void start(String area, String name, UUID player) {
        synchronized (LOCK) {
            if (active != null) {
                throw new IllegalStateException("'" + active.area + "/" + active.name
                    + "' is already recording.");
            }
            Capture capture = new Capture(area, name, player);
            capture.inbound = PacketAdapters.registerInbound((PlayerPacketWatcher) (ref, packet) ->
                capture.observe(TO_SERVER, ref, packet));
            capture.outbound = PacketAdapters.registerOutbound((PlayerPacketWatcher) (ref, packet) ->
                capture.observe(TO_CLIENT, ref, packet));
            active = capture;
        }
    }

    /**
     * Stops the active capture and writes it, if there is one.
     *
     * @return what was written, as {@code area/name}, or null if nothing was recording
     */
    public static String stop() {
        Capture capture;
        synchronized (LOCK) {
            capture = active;
            active = null;
        }
        if (capture == null) {
            return null;
        }
        capture.recording = false;
        PacketAdapters.deregisterInbound(capture.inbound);
        PacketAdapters.deregisterOutbound(capture.outbound);
        CalibrationReport.write(capture.area, capture.name, capture.render());
        return capture.area + "/" + capture.name;
    }

    private void observe(String direction, PlayerRef ref, Packet packet) {
        if (!recording || packet == null) {
            return;
        }
        if (player != null && ref != null && !player.equals(ref.getUuid())) {
            return;
        }

        String packetName = PacketDump.nameOf(packet);
        String key = direction + " " + packetName;
        String described = PacketDump.describe(packet);
        long now = System.nanoTime();

        totals.merge(key, 1, Integer::sum);
        recordPopulatedFields(key, packet);

        synchronized (log) {
            Long previous = lastSeen.put(key, now);
            if (previous != null) {
                gaps.computeIfAbsent(key, unused -> new ArrayList<>())
                    .add((now - previous) / 1_000_000.0);
            }
            log.append(String.format("%8.2fs  %s  %-26s %s%n",
                (now - start) / 1_000_000_000.0, direction, packetName, described));
            lastNanos = now;
            count++;
        }
    }

    private void recordPopulatedFields(String key, Packet packet) {
        Map<String, Integer> counts = populated.computeIfAbsent(key,
            unused -> Collections.synchronizedMap(new TreeMap<>()));
        for (Field field : packet.getClass().getFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            try {
                if (field.get(packet) != null) {
                    counts.merge(field.getName(), 1, Integer::sum);
                }
            } catch (IllegalAccessException ignored) {
                // Not readable on this build; the remaining fields still tell the story.
            }
        }
    }

    private String render() {
        StringBuilder report = new StringBuilder();
        report.append("Calibration: ").append(area).append('/').append(name).append("\n");
        report.append("C>S is what the client sent, S>C is what the server sent back.\n\n");

        String body;
        double seconds;
        int total;
        Map<String, List<Double>> intervals;
        synchronized (log) {
            if (count == 0) {
                return report.append("No packets were recorded.\n").toString();
            }
            body = log.toString();
            seconds = (lastNanos - start) / 1_000_000_000.0;
            total = count;
            intervals = new TreeMap<>(gaps);
        }
        report.append(body);

        report.append("\n=================================== summary\n");
        report.append(String.format(" %d packets over %.1fs%n%n", total, seconds));

        for (Map.Entry<String, Integer> entry : new TreeMap<>(totals).entrySet()) {
            List<Double> seen = intervals.getOrDefault(entry.getKey(), List.of());
            String cadence = "";
            if (!seen.isEmpty()) {
                List<Double> sorted = new ArrayList<>(seen);
                sorted.sort(Double::compareTo);
                cadence = String.format("  median gap %.1fms", sorted.get(sorted.size() / 2));
            }
            report.append(String.format(" %-30s %5d%s%n", entry.getKey(), entry.getValue(), cadence));

            Map<String, Integer> fields = populated.getOrDefault(entry.getKey(), Map.of());
            for (Map.Entry<String, Integer> field : new TreeMap<>(fields).entrySet()) {
                report.append(String.format("      %-26s populated in %d of %d%n",
                    field.getKey(), field.getValue(), entry.getValue()));
            }
        }

        report.append("\nA field absent from a packet's list was never populated, and a mock");
        report.append("\nshould leave it null. Angles are radians on the wire.\n");
        return report.toString();
    }
}
