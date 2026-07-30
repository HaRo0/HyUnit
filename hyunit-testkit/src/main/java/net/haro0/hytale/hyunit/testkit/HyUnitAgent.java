package net.haro0.hytale.hyunit.testkit;

import net.haro0.hytale.hyunit.test.HyUnitAgentTransformer;

import java.lang.instrument.Instrumentation;

/**
 * Java agent entry point, for running HyUnit outside JUnit.
 *
 * <p>The transform has to be installed before any server class loads. Under JUnit the
 * {@code hyunit-testkit-junit5} adapter does that from a launcher-session listener. With another
 * runner, launch with {@code -javaagent:hyunit-testkit.jar} so the JVM installs it before your
 * code runs at all, or call {@link TestServer#installAgent()} as the very first statement.
 */
public final class HyUnitAgent {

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
        // Without this, a later defensive TestServer.installAgent() would add a second transformer
        // and the JVM would reject World with a duplicate worldTicker field.
        TestServer.markAgentInstalled();
    }

    /**
     * Installs the transform on dynamic attach. Only useful before server classes have loaded.
     *
     * @param args ignored
     * @param instrumentation supplied by the JVM
     */
    public static void agentmain(String args, Instrumentation instrumentation) {
        premain(args, instrumentation);
    }
}
