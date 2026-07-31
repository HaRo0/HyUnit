package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.calibration.IngameStart;
import net.haro0.hytale.hyunit.calibration.auth.RealClientAccess;
import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

/**
 * Adds the auth-mode override at the start of the launcher session for runs that expect a real
 * client — either because they wait to be started from in-game, or because they asked for an auth
 * mode a retail client will accept. Without it, bots cannot complete a login on such a server and
 * every join fails.
 *
 * <p>Has to happen here rather than in an extension: the transform must land before
 * {@code InitialPacketHandler} loads, which happens while {@code HytaleServerExtension} boots, and
 * session listeners are the only hook guaranteed to run before any test class.
 *
 * <p>Lives in this module's <strong>test</strong> sources, alongside the unpublished
 * {@code hyunit-calibration} it depends on. Nothing a consumer resolves contains either, so a
 * released HyUnit has no path to a server a real client can join.
 */
public final class RealClientSessionListener implements LauncherSessionListener {

    @Override
    public void launcherSessionOpened(LauncherSession session) {
        if (IngameStart.requested() || expectsARealClient()) {
            RealClientAccess.install();
        }
    }

    /** True when the run asked for anything other than the development-login default. */
    private static boolean expectsARealClient() {
        String mode = System.getProperty("hyunit.authMode");
        return mode != null && !mode.isBlank() && !"insecure".equals(mode);
    }
}
