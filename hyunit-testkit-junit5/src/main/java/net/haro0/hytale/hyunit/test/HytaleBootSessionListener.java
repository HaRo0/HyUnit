package net.haro0.hytale.hyunit.test;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

/**
 * Installs the World/WorldTicker transform at the very start of the JUnit launcher
 * session — before any test class (and therefore before any server class) is loaded.
 * This is required because the instrument-based transform can only add the
 * {@code worldTicker} field if {@code World} is transformed on its first load.
 *
 * <p>Registered via {@code META-INF/services/org.junit.platform.launcher.LauncherSessionListener}.
 * Server shutdown happens here at session close (it terminates the JVM).
 */
public final class HytaleBootSessionListener implements LauncherSessionListener {

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        HytaleServerHarness.installAgent();
    }

    @Override
    public void launcherSessionClosed(LauncherSession session) {
        HytaleServerHarness.shutdown();
    }
}
