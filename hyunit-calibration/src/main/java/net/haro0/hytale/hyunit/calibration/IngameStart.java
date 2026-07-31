package net.haro0.hytale.hyunit.calibration;

import java.time.Duration;

/**
 * A gate that holds a test after its setup until a player in the world runs {@code /hyunit start}.
 *
 * <p>Off unless {@code hyunit.awaitIngameStart} is set, so an ordinary run is untouched. Switched
 * on, the server boots, everything the test arranges is in place, and nothing proceeds until
 * somebody says go from inside the game — which is the only way to watch a test happen rather than
 * read about it afterwards.
 *
 * <p>Needs a retail client on the server, so it needs {@code authMode=authenticated} and the
 * transform {@code RealClientAccess} installs. Both are in this module and neither is published:
 * a released HyUnit has no way to reach any of it.
 *
 * <p>A start signal is remembered rather than missed. Typing the command before the test reaches
 * the gate releases it anyway, and each signal releases exactly one wait, so a run of several
 * gated tests is stepped through one {@code /hyunit start} at a time.
 */
public final class IngameStart {

    private static final Object LOCK = new Object();

    private static boolean signalled;

    private IngameStart() {
    }

    /** Whether {@code hyunit.awaitIngameStart} asked for the gate. */
    public static boolean requested() {
        return Boolean.getBoolean("hyunit.awaitIngameStart");
    }

    /**
     * Blocks until a player runs {@code /hyunit start}, if the gate was requested. Does nothing
     * otherwise, so a test can call it unconditionally.
     *
     * @param timeout how long to wait before giving up
     * @throws AssertionError if the gate was requested and nobody started it in time
     */
    public static void awaitIfRequested(Duration timeout) {
        if (!requested()) {
            return;
        }
        long deadline = System.nanoTime() + timeout.toNanos();
        synchronized (LOCK) {
            while (!signalled) {
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) {
                    throw new AssertionError("No player ran /hyunit start within " + timeout
                        + ". Join the server with a client and run it, or unset"
                        + " hyunit.awaitIngameStart.");
                }
                try {
                    LOCK.wait(Math.max(1L, remaining / 1_000_000L));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted waiting for /hyunit start", e);
                }
            }
            signalled = false;
        }
    }

    /** Releases one waiting test, or the next one to arrive. */
    public static void signal() {
        synchronized (LOCK) {
            signalled = true;
            LOCK.notifyAll();
        }
    }
}
