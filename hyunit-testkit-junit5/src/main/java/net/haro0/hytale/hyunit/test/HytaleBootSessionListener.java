package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestServer;
import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

/**
 * Installs the World/WorldTicker transform at the very start of the JUnit launcher session,
 * before any test class — and therefore any server class — is loaded. The instrumentation-based
 * transform can only add the {@code worldTicker} field if {@code World} is transformed on its
 * first load.
 *
 * <p>Registered via {@code META-INF/services/org.junit.platform.launcher.LauncherSessionListener}.
 * It arms itself only when {@code hyunit.autoInstallAgent} is set, so that merely having the
 * testkit on a consumer's classpath does not attach an agent to their unrelated test runs.
 */
public final class HytaleBootSessionListener implements LauncherSessionListener {

    public static final String AUTO_INSTALL_PROPERTY = "hyunit.autoInstallAgent";

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        if (enabled()) {
            TestServer.installAgent();
        }
    }

    @Override
    public void launcherSessionClosed(LauncherSession session) {
        if (enabled()) {
            TestServer.shutdown();
        }
    }

    private static boolean enabled() {
        return System.getProperty(AUTO_INSTALL_PROPERTY) != null;
    }
}
