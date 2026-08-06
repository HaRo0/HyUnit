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
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Records the packets flowing to and from one player, and renders them as a calibration report.
 *
 * <p>Both directions are captured because a mock needs both halves: what a client sends is what it
 * has to reproduce, and what the server sends back is what it has to expect and answer. The report
 * shows which packets appear, how often, and which fields are actually populated — a field that is
 * never set in a capture is one the mock should leave null.
 */
public final class Capture {

    /**
     * Logged packets are capped: a login alone streams hundreds of asset packets.
     *
     * <p>Generous, because the cap keeps the <em>earliest</em> packets and a recording now runs
     * until it is stopped. A caller starts recording, walks to where the action is and then performs
     * it, so a low cap would spend itself on the approach and drop the thing being calibrated.
     * Counts and field-population survive the cap regardless — only the per-packet log is bounded.
     */
    private static final int MAX_LOGGED = 50_000;

    private static final String TO_SERVER = "C>S";
    private static final String TO_CLIENT = "S>C";

    // One capture at a time, so the toggle has something unambiguous to stop.
    private static final Object LOCK = new Object();

    private static Capture active;

    static {
        // A timed capture always wrote itself. A toggled one only writes when someone remembers to
        // stop it, so a server that ends its hold — or is killed — with a recording open would throw
        // the whole session away. Writing on the way out costs nothing and is the difference between
        // losing a capture and merely stopping it late.
        Runtime.getRuntime().addShutdownHook(new Thread(Capture::stop, "hyunit-calibrate-flush"));
    }

    private final String target;
    private final UUID player;
    private final List<Sample> samples = Collections.synchronizedList(new ArrayList<>());
    private final Map<String, Map<String, Integer>> populated =
        Collections.synchronizedMap(new LinkedHashMap<>());
    private final Map<String, Integer> totals = Collections.synchronizedMap(new TreeMap<>());
    private final AtomicInteger dropped = new AtomicInteger();
    private final long start = System.nanoTime();

    private PacketFilter inbound;
    private PacketFilter outbound;

    private volatile boolean recording = true;

    private Capture(String target, UUID player) {
        this.target = target;
        this.player = player;
    }

    /**
     * What is being recorded right now, or null if nothing is.
     *
     * @return the active capture's name, or null
     */
    public static String recording() {
        synchronized (LOCK) {
            return active == null ? null : active.target;
        }
    }

    /**
     * Starts recording both directions until {@link #stop()} is called.
     *
     * <p>Open-ended rather than timed: how long an action takes is not something the person
     * performing it should have to predict, and a fixed window that expires mid-action produces a
     * capture that certifies half of one.
     *
     * @param target what is being calibrated, used as the file name
     * @param player the player whose traffic to record
     * @throws IllegalStateException if a capture is already running
     */
    public static void start(String target, UUID player) {
        synchronized (LOCK) {
            if (active != null) {
                throw new IllegalStateException("'" + active.target + "' is already recording.");
            }
            Capture capture = new Capture(target, player);
            // The handles the adapters hand back are what makes stopping clean: without
            // deregistering, every capture would leave a watcher on the packet path for the life of
            // the server, and a session covering ten areas would end up with twenty.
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
     * @return the name that was written, or null if nothing was recording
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
        CalibrationReport.write(capture.target, capture.render());
        return capture.target;
    }

    private void observe(String direction, PlayerRef ref, Packet packet) {
        if (!recording || packet == null) {
            return;
        }
        if (player != null && ref != null && !player.equals(ref.getUuid())) {
            return;
        }

        String key = direction + " " + PacketDump.nameOf(packet);
        totals.merge(key, 1, Integer::sum);
        recordPopulatedFields(key, packet);

        if (samples.size() < MAX_LOGGED) {
            samples.add(new Sample(System.nanoTime(), direction, PacketDump.nameOf(packet),
                PacketDump.describe(packet)));
        } else {
            dropped.incrementAndGet();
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
        List<Sample> copy;
        synchronized (samples) {
            copy = new ArrayList<>(samples);
        }

        StringBuilder report = new StringBuilder();
        report.append("Calibration: ").append(target).append("\n");
        report.append("C>S is what the client sent, S>C is what the server sent back.\n\n");
        if (copy.isEmpty()) {
            return report.append("No packets were recorded.\n").toString();
        }

        Map<String, Long> lastSeen = new LinkedHashMap<>();
        Map<String, List<Double>> gaps = new TreeMap<>();

        for (Sample sample : copy) {
            String key = sample.direction() + " " + sample.name();
            Long previous = lastSeen.put(key, sample.nanos());
            if (previous != null) {
                gaps.computeIfAbsent(key, unused -> new ArrayList<>())
                    .add((sample.nanos() - previous) / 1_000_000.0);
            }
            report.append(String.format("%8.2fs  %s  %-26s %s%n",
                (sample.nanos() - start) / 1_000_000_000.0, sample.direction(), sample.name(),
                sample.description()));
        }

        int lost = dropped.get();
        if (lost > 0) {
            report.append(String.format("%n... %d further packets were counted but not logged;"
                + " the per-packet log is capped at %d.%n", lost, MAX_LOGGED));
        }

        double seconds = (copy.get(copy.size() - 1).nanos() - start) / 1_000_000_000.0;
        Map<String, Integer> counted = new TreeMap<>(totals);
        int total = counted.values().stream().mapToInt(Integer::intValue).sum();

        report.append("\n=================================== summary\n");
        report.append(String.format(" %d packets over %.1fs%n%n", total, seconds));

        for (Map.Entry<String, Integer> entry : counted.entrySet()) {
            List<Double> intervals = gaps.getOrDefault(entry.getKey(), List.of());
            String cadence = "";
            if (!intervals.isEmpty()) {
                List<Double> sorted = new ArrayList<>(intervals);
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

    private record Sample(long nanos, String direction, String name, String description) {
    }
}
