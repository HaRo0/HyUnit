package net.haro0.hytale.hyunit.calibration;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.server.core.io.adapter.PacketAdapters;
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

    /** Logged packets are capped: a login alone streams hundreds of asset packets. */
    private static final int MAX_LOGGED = 2000;

    private static final String TO_SERVER = "C>S";
    private static final String TO_CLIENT = "S>C";

    private record Sample(long nanos, String direction, String name, String description) {
    }

    private final String target;
    private final UUID player;
    private final List<Sample> samples = Collections.synchronizedList(new ArrayList<>());
    private final Map<String, Map<String, Integer>> populated =
        Collections.synchronizedMap(new LinkedHashMap<>());
    private final Map<String, Integer> totals = Collections.synchronizedMap(new TreeMap<>());
    private final AtomicInteger dropped = new AtomicInteger();
    private final long start = System.nanoTime();

    private volatile boolean recording = true;

    private Capture(String target, UUID player) {
        this.target = target;
        this.player = player;
    }

    /**
     * Starts recording both directions, and writes {@code <target>.txt} once {@code seconds} have
     * elapsed.
     *
     * @param target what is being calibrated, used as the file name
     * @param player the player whose traffic to record
     * @param seconds how long to record for
     */
    public static void start(String target, UUID player, int seconds) {
        Capture capture = new Capture(target, player);
        PacketAdapters.registerInbound((PlayerPacketWatcher) (ref, packet) ->
            capture.observe(TO_SERVER, ref, packet));
        PacketAdapters.registerOutbound((PlayerPacketWatcher) (ref, packet) ->
            capture.observe(TO_CLIENT, ref, packet));

        Thread finish = new Thread(() -> {
            try {
                Thread.sleep(seconds * 1000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            capture.recording = false;
            CalibrationReport.write(target, capture.render());
        }, "hyunit-calibrate-" + target);
        finish.setDaemon(true);
        finish.start();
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
}
