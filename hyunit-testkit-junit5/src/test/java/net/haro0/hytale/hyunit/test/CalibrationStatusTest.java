package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.protocol.Packet;
import net.haro0.hytale.hyunit.testkit.Sends;
import net.haro0.hytale.hyunit.testkit.Uncalibrated;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Keeps calibration status honest in both directions: nothing may claim to be uncalibrated once its
 * capture exists, nothing that sends a packet may go unmarked without one, the number of
 * unmarked-by-evidence members may only fall, and the table the README publishes is the one the
 * annotations imply.
 */
class CalibrationStatusTest {

    private static final String TABLE_BEGIN = "<!-- calibration-status:begin -->";

    private static final String TABLE_END = "<!-- calibration-status:end -->";

    @Test
    void nothingIsMarkedUncalibratedOnceItsCaptureExists() {
        List<String> stale = new ArrayList<>();
        for (AnnotatedElement element : annotated()) {
            String area = element.getAnnotation(Uncalibrated.class).area();
            if (GuardPaths.hasCapture(area)) {
                stale.add(element + " -> " + area);
            }
        }
        assertTrue(stale.isEmpty(),
            "A capture exists for these areas, so the members are no longer uncalibrated. Drop the"
                + " annotation, write the calibration test, and lower uncalibrated-count.txt: "
                + stale);
    }

    @Test
    void everySendIsEitherMarkedUncalibratedOrBackedByACapture() {
        String captures = allCaptureText();
        List<String> unmarked = new ArrayList<>();

        for (Class<?> type : GuardPaths.publishedClasses()) {
            for (Method method : type.getDeclaredMethods()) {
                if (!Modifier.isPublic(method.getModifiers()) || !sendsAPacket(method)) {
                    continue;
                }
                if (method.isAnnotationPresent(Uncalibrated.class)
                    || type.isAnnotationPresent(Uncalibrated.class)) {
                    continue;
                }
                if (packetNames(method).stream().noneMatch(captures::contains)) {
                    unmarked.add(method.toString());
                }
            }
        }

        assertTrue(unmarked.isEmpty(),
            "These methods send a packet but are neither marked @Uncalibrated nor covered by a"
                + " committed capture, so nothing records whether their wire shape was ever"
                + " checked: " + unmarked);
    }

    @Test
    void theNumberOfUncalibratedMembersNeverRises() {
        Path floorFile = GuardPaths.captureDir().resolve("uncalibrated-count.txt");
        assertTrue(Files.isRegularFile(floorFile), "Missing ratchet file " + floorFile);
        int floor;
        try {
            floor = Integer.parseInt(Files.readString(floorFile).trim());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        int live = annotated().size();
        assertTrue(live <= floor,
            "There are " + live + " @Uncalibrated members but the committed floor is " + floor
                + ". The floor may only be lowered, and only when a capture retires the annotation."
                + " Adding uncalibrated members on top of it is what this ratchet exists to stop.");
    }

    @Test
    void theStatusTableInTheReadmeIsTheOneTheAnnotationsImply() {
        String text;
        try {
            text = Files.readString(GuardPaths.statusReadme()).replace("\r\n", "\n");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        int begin = text.indexOf(TABLE_BEGIN);
        int end = text.indexOf(TABLE_END);
        assertTrue(begin >= 0 && end > begin,
            "hyunit-testkit/README.md must delimit its calibration status table with "
                + TABLE_BEGIN + " and " + TABLE_END + ", so this test owns it and it cannot drift"
                + " from the annotations.");

        assertEquals(statusTable(), text.substring(begin + TABLE_BEGIN.length(), end).strip(),
            "The documented calibration status no longer matches the @Uncalibrated annotations."
                + " Replace the delimited block in hyunit-testkit/README.md with the expected text"
                + " above.");
    }

    private static String statusTable() {
        Map<String, Integer> counts = new TreeMap<>();
        for (AnnotatedElement element : annotated()) {
            counts.merge(element.getAnnotation(Uncalibrated.class).area(), 1, Integer::sum);
        }
        List<Map.Entry<String, Integer>> rows = new ArrayList<>(counts.entrySet());
        rows.sort(Map.Entry.<String, Integer>comparingByValue().reversed()
            .thenComparing(Map.Entry.comparingByKey()));

        StringBuilder table = new StringBuilder("| Area | Members awaiting a capture |\n|---|---|");
        for (Map.Entry<String, Integer> row : rows) {
            table.append("\n| `").append(row.getKey()).append("` | ").append(row.getValue())
                .append(" |");
        }
        return table.toString();
    }

    private static List<AnnotatedElement> annotated() {
        List<AnnotatedElement> found = new ArrayList<>();
        for (Class<?> type : GuardPaths.publishedClasses()) {
            if (type.isAnnotationPresent(Uncalibrated.class)) {
                found.add(type);
            }
            for (Method method : type.getDeclaredMethods()) {
                if (method.isAnnotationPresent(Uncalibrated.class)) {
                    found.add(method);
                }
            }
        }
        return found;
    }

    private static boolean sendsAPacket(Method method) {
        return !packetNames(method).isEmpty();
    }

    private static List<String> packetNames(Method method) {
        List<String> names = new ArrayList<>();
        Sends sends = method.getAnnotation(Sends.class);
        if (sends != null) {
            for (Class<? extends Packet> packet : sends.value()) {
                names.add(packet.getSimpleName());
            }
        }
        for (Class<?> parameter : method.getParameterTypes()) {
            // The generic escape hatch takes Packet itself and sends nothing in particular.
            if (Packet.class.isAssignableFrom(parameter) && !parameter.equals(Packet.class)) {
                names.add(parameter.getSimpleName());
            }
        }
        return names;
    }

    private static String allCaptureText() {
        StringBuilder text = new StringBuilder();
        for (Path capture : GuardPaths.captures()) {
            try {
                text.append(Files.readString(capture)).append('\n');
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return text.toString();
    }
}
