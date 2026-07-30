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

    private static final PrintStream OUT = CalibrationTool.out();

    private CalibrationReport() {
    }

    /**
     * Writes {@code calibration/<name>.txt} under the server's working directory.
     *
     * @param name what was calibrated, used as the file name
     * @param content the report to write
     */
    public static void write(String name, String content) {
        Path file = Path.of("calibration", name + ".txt");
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
}
