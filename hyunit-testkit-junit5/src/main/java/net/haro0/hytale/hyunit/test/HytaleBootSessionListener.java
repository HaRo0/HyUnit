package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestServer;
import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

/**
 * Fails a HyUnit run at the earliest possible moment when the agent was not installed, and shuts
 * the server down when the session ends.
 *
 * <p>It no longer installs anything. The transform is applied by {@code -javaagent} before any
 * application class loads, which is the only point at which {@code World} can still gain the
 * {@code worldTicker} field. What is left worth doing here is failing at session open, with a
 * message naming the missing JVM argument, rather than at the first mystifying assertion.
 *
 * <p>Registered via {@code META-INF/services/org.junit.platform.launcher.LauncherSessionListener}.
 * It arms itself only when {@code hyunit.autoInstallAgent} is set, so that merely having the
 * testkit on a consumer's classpath does not fail their unrelated test runs.
 */
public final class HytaleBootSessionListener implements LauncherSessionListener {

    /**
     * The property that arms this listener. Set by the Gradle plugin on the test task it registers,
     * and by nothing else — so a consumer who merely has the testkit on a classpath does not have
     * their unrelated test runs fail on a missing agent.
     */
    public static final String AUTO_INSTALL_PROPERTY = "hyunit.autoInstallAgent";

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        if (enabled()) {
            TestServer.requireAgent();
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
