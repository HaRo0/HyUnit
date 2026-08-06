package net.haro0.hytale.hyunit.calibration;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Holds where a capture lands. A calibration run and the guards that read its output have to agree
 * on one directory, and the property is what lets a run be aimed at the repo instead of at the
 * server's working directory.
 */
class CalibrationReportTest {

    @Test
    void unsetLandsBesideTheServer() {
        String previous = System.getProperty(CalibrationReport.CAPTURE_DIR);
        System.clearProperty(CalibrationReport.CAPTURE_DIR);
        try {
            assertEquals(Path.of("calibration", "movement", "walking.txt"),
                CalibrationReport.fileFor("movement", "walking"),
                "Unset, a capture belongs under the server's working directory, exactly as before"
                    + " the property existed.");
        } finally {
            if (previous != null) {
                System.setProperty(CalibrationReport.CAPTURE_DIR, previous);
            }
        }
    }

    @Test
    void theCaptureDirectoryIsWhereTheGuardsLook() {
        String previous = System.getProperty(CalibrationReport.CAPTURE_DIR);
        System.setProperty(CalibrationReport.CAPTURE_DIR, "some/committed/place");
        try {
            assertEquals(Path.of("some/committed/place", "movement", "walking.txt"),
                CalibrationReport.fileFor("movement", "walking"),
                "A run aimed at the guards' capture directory has to write one directory deep,"
                    + " which is the depth GuardPaths.captures() walks.");
        } finally {
            if (previous == null) {
                System.clearProperty(CalibrationReport.CAPTURE_DIR);
            } else {
                System.setProperty(CalibrationReport.CAPTURE_DIR, previous);
            }
        }
    }
}
