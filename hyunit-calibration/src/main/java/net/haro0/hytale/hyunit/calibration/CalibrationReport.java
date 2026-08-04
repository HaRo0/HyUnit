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
     * Writes {@code <name>.txt} into the capture directory.
     *
     * @param name what was calibrated, used as the file name
     * @param content the report to write
     */
    public static void write(String name, String content) {
        Path file = fileFor(name);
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
     * Where a capture of {@code name} belongs. {@code hyunit.captureDir} is the same property the
     * guards read to decide whether an area has been calibrated, so pointing a run at it lands the
     * capture where {@code CalibrationStatusTest} will already look for it. Unset, the file goes
     * under the server's working directory, which is where a run that is not aimed anywhere should
     * leave it.
     */
    static Path fileFor(String name) {
        String dir = System.getProperty(CAPTURE_DIR, "calibration");
        return Path.of(dir, name + ".txt");
    }
}
