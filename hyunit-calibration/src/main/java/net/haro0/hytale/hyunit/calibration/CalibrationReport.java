package net.haro0.hytale.hyunit.calibration;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Writes a calibration result to a file named after what was calibrated, so the findings do not
 * have to be scraped back out of console output.
 */
public final class CalibrationReport {

    static final String CAPTURE_DIR = "hyunit.captureDir";

    private static final PrintStream OUT = CalibrationTool.out();

    private CalibrationReport() {
    }

    /**
     * Writes {@code <area>/<name>.txt} into the capture directory.
     *
     * @param area the calibration area, which is the directory
     * @param name what within it was recorded, used as the file name
     * @param content the report to write
     */
    public static void write(String area, String name, String content) {
        Path file = fileFor(area, name);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, content);
            announce("wrote " + file.toAbsolutePath());
        } catch (IOException e) {
            announce("failed to write " + file.toAbsolutePath() + ": " + e);
        }
    }

    /**
     * Reports progress on the console, bypassing the server's logger so it is visible even when
     * the server has been booted quietly.
     *
     * @param message what to report
     */
    public static void announce(String message) {
        OUT.println("[HyUnit] " + message);
    }

    /**
     * Where a capture belongs: a file per recording, inside a directory per area. One area usually
     * takes several recordings — {@code interaction} is breaking, placing and attacking rather than
     * one action — and a directory is what lets them accumulate without one overwriting the next.
     *
     * <p>{@code hyunit.captureDir} is the same property the guards read, so pointing a run at it
     * lands captures where {@code CalibrationStatusTest} already looks. Unset, they go under the
     * server's working directory, which is where a run that is not aimed anywhere should leave them.
     */
    static Path fileFor(String area, String name) {
        String dir = System.getProperty(CAPTURE_DIR, "calibration");
        return Path.of(dir, area, name + ".txt");
    }
}
