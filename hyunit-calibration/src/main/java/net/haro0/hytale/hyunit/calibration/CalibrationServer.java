package net.haro0.hytale.hyunit.calibration;

import net.haro0.hytale.hyunit.testkit.TestServer;

import java.io.File;

/**
 * Boots a server with the calibration plugin loaded and holds it open, so a real client can join
 * and drive the recording with {@code /calibrate}.
 *
 * <p>Run with {@code ./gradlew :hyunit-calibration:calibrationServer}. Options, as system
 * properties: {@code hyunit.holdSeconds} (default 900), {@code hyunit.port} (default 25599).
 */
public final class CalibrationServer {

    private CalibrationServer() {
    }

    /**
     * Boots the server and waits.
     *
     * @param args ignored
     * @throws Exception if the server fails to start or the wait is interrupted
     */
    public static void main(String[] args) throws Exception {
        int holdSeconds = Integer.getInteger("hyunit.holdSeconds", 900);
        CalibrationTool.bootQuietly();

        CalibrationReport.announce("server listening on 127.0.0.1:" + TestServer.port());
        CalibrationReport.announce("working directory: " + new File(".").getCanonicalPath());
        CalibrationReport.announce("join, then run: /hyunit calibrate <area> <name>");
        CalibrationReport.announce("  e.g. /hyunit calibrate movement walking — again to stop.");
        CalibrationReport.announce("holding for " + holdSeconds + "s.");

        Thread.sleep(holdSeconds * 1000L);
        TestServer.shutdown();
    }
}
