package net.haro0.hytale.hyunit.calibration.auth;

import com.hypixel.hytale.plugin.early.ClassTransformer;
import lombok.RequiredArgsConstructor;
import net.haro0.hytale.hyunit.testkit.HyUnitAgent;
import net.haro0.hytale.hyunit.testkit.TestServer;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;

/**
 * Lets a retail client and simulated players share one server, by installing
 * {@link AuthModeTransformer} on top of the transforms the published agent installs.
 *
 * <p>Call this instead of {@code TestServer.installAgent()} and before {@code TestServer.boot()}:
 * the transform has to land before {@code InitialPacketHandler} loads, which happens during boot.
 * Booting with {@code -Dhyunit.authMode=authenticated} then gives a server a real client will join
 * and bots still can.
 *
 * <p>Nothing in the published artifacts reaches this. A released HyUnit boots {@code insecure}
 * servers that only simulated players can join, and installs no auth transform at all.
 */
public final class RealClientAccess {

    private static boolean installed;

    private RealClientAccess() {
    }

    /**
     * Installs the published agent's transforms and the auth-mode override. Idempotent, and safe to
     * call from a process already launched with {@code -javaagent}.
     */
    public static synchronized void install() {
        if (installed) {
            return;
        }
        TestServer.requireAgent();
        Instrumentation instrumentation = HyUnitAgent.instrumentation();
        // Not the retransforming overload. It would never have retransformed anything — that needs
        // an explicit retransformClasses call and nothing makes one — but it does require the agent
        // to declare Can-Retransform-Classes, which hyunit-testkit's manifest sets to false. Asking
        // for a capability nothing uses threw UnsupportedOperationException before the server bound
        // its port. This transform only ever has to catch InitialPacketHandler on first load, and
        // every caller installs it before the server boots.
        instrumentation.addTransformer(new Bridge(new AuthModeTransformer()));
        installed = true;
    }

    /** Adapts an early-plugin {@code ClassTransformer} onto the instrumentation API. */
    @RequiredArgsConstructor
    private static final class Bridge implements ClassFileTransformer {

        private final ClassTransformer delegate;

        @Override
        public byte[] transform(ClassLoader loader, String internalName, Class<?> beingRedefined,
                                ProtectionDomain domain, byte[] classBytes) {
            if (internalName == null) {
                return null;
            }
            try {
                return delegate.transform(internalName.replace('/', '.'), internalName, classBytes);
            } catch (Throwable t) {
                // A throwing ClassFileTransformer is silently ignored by the JVM, which is hard to
                // diagnose, so surface it loudly.
                System.err.println("[HyUnit][calibration] FAILED to transform " + internalName
                    + ": " + t);
                t.printStackTrace();
                return null;
            }
        }
    }
}
