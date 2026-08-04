package net.haro0.hytale.hyunit.testkit;

import net.haro0.hytale.hyunit.test.HyUnitAgentTransformer;

import java.lang.instrument.Instrumentation;

/**
 * Java agent entry point. This is the only way the transform is installed.
 *
 * <p>The rewrite has to happen the first time {@code World} is loaded, because it adds a field and
 * a field cannot be added to a class the JVM has already defined. Launching with
 * {@code -javaagent:hyunit-testkit.jar} is what guarantees that: the JVM runs {@link #premain}
 * before any application class loads, so nothing can have touched a server class first.
 *
 * <p>HyUnit used to attach to its own running JVM instead, which spared the caller a JVM argument.
 * That is gone. Self-attach needs a JDK that still permits it — the JVM already warns about
 * dynamically loaded agents and is set to refuse them by default in a later release — and it cost a
 * dependency whose only use was one call. The Gradle plugin passes the argument, so a consumer
 * using it notices nothing.
 */
public final class HyUnitAgent {

    private static volatile Instrumentation instrumentation;

    private HyUnitAgent() {
    }

    /**
     * Installs the transform at JVM startup.
     *
     * @param args ignored
     * @param instrumentation supplied by the JVM
     */
    public static void premain(String args, Instrumentation instrumentation) {
        // Registered without retransform capability, matching Can-Retransform-Classes in the
        // manifest: at premain time no server class has loaded, so there is nothing to redefine.
        instrumentation.addTransformer(new HyUnitAgentTransformer());
        HyUnitAgent.instrumentation = instrumentation;
        TestServer.markAgentInstalled();
    }

    /**
     * Installs the transform on dynamic attach, for a launcher that still performs one.
     * {@link #premain} is the supported path.
     *
     * @param args ignored
     * @param instrumentation supplied by the JVM
     */
    public static void agentmain(String args, Instrumentation instrumentation) {
        premain(args, instrumentation);
    }

    /**
     * The handle the JVM gave the agent, for installing a further transform beside HyUnit's own.
     *
     * @return the instrumentation handle
     * @throws IllegalStateException if this JVM was not launched with the agent
     */
    public static Instrumentation instrumentation() {
        Instrumentation captured = instrumentation;
        if (captured == null) {
            throw new IllegalStateException(TestServer.MISSING_AGENT);
        }
        return captured;
    }
}
