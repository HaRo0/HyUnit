package net.haro0.hytale.hyunit.calibration;

import net.haro0.hytale.hyunit.calibration.auth.RealClientAccess;
import net.haro0.hytale.hyunit.testkit.TestServer;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;

/**
 * Shared plumbing for tools that boot a server and watch what a real client does.
 *
 * <p>Calibration tools exist to answer questions the server jar cannot: how often a client sends a
 * packet, which fields it populates, what units it uses. Their output is a measurement to compare
 * the simulated player against, not an assertion — nothing here is part of the published library.
 */
public final class CalibrationTool {

    private CalibrationTool() {
    }

    /**
     * The process's stdout, with auto-flush on. Not {@code System.out}: the server's logger
     * replaces it during boot, and it does not auto-flush when the output is a pipe.
     *
     * @return a stream that reaches the console immediately
     */
    public static PrintStream out() {
        return new PrintStream(new FileOutputStream(FileDescriptor.out), true);
    }

    /**
     * Boots the server with its output discarded, so only the tool's own reporting appears. The
     * server's logger binds to whatever stream is installed when it initialises, so pointing it at
     * a sink keeps it quiet for the rest of the run.
     *
     * <p>Pass {@code -Dhyunit.serverLogs=true} to boot normally and get the full log.
     *
     * @return the booted server
     */
    public static TestServer bootQuietly() {
        if (Boolean.getBoolean("hyunit.serverLogs")) {
            RealClientAccess.install();
            return TestServer.boot();
        }

        PrintStream realOut = System.out;
        PrintStream realErr = System.err;
        PrintStream sink = new PrintStream(OutputStream.nullOutputStream(), false);
        try {
            System.setOut(sink);
            System.setErr(sink);
            RealClientAccess.install();
            return TestServer.boot();
        } finally {
            System.setOut(realOut);
            System.setErr(realErr);
        }
    }
}
