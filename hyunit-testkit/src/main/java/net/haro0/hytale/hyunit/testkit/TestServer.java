package net.haro0.hytale.hyunit.testkit;

import com.hypixel.hytale.LateMain;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.universe.Universe;
import net.bytebuddy.agent.ByteBuddyAgent;
import net.haro0.hytale.hyunit.test.HyUnitAgentTransformer;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;

import java.lang.instrument.Instrumentation;
import java.util.Locale;

/**
 * A real Hytale server running inside the test JVM.
 *
 * <p>One server exists per JVM. Before any server class loads, the {@code World}/
 * {@code WorldTicker} transform is installed through {@link Instrumentation}, so the same
 * bytecode rewrite used in production applies here — but on the system classloader, which is
 * what lets test code and server code share types.
 *
 * <p>This type has no test-framework dependency. Under JUnit 5 the
 * {@code hyunit-testkit-junit5} artifact installs the agent and boots automatically; any other
 * runner must call {@link #installAgent()} before touching server classes, or launch with
 * {@code -javaagent}.
 */
public final class TestServer {

    private static volatile boolean agentInstalled;
    private static volatile boolean booted;
    private static TestServer instance;

    private TestWorld defaultWorld;

    private TestServer() {
    }

    /** The loopback port the test server binds. Overridable with {@code -Dhyunit.port}. */
    public static int port() {
        return Integer.getInteger("hyunit.port", 25599);
    }

    /**
     * Installs the World/WorldTicker transform. Must run before any {@code World} or
     * {@code WorldTicker} class is loaded, because the instrumentation-based transform can only
     * add the {@code worldTicker} field on first load.
     */
    public static synchronized void installAgent() {
        if (agentInstalled) {
            return;
        }
        Instrumentation instrumentation = ByteBuddyAgent.install();
        instrumentation.addTransformer(new HyUnitAgentTransformer(), true);

        for (Class<?> c : instrumentation.getAllLoadedClasses()) {
            String n = c.getName();
            if (n.equals("com.hypixel.hytale.server.core.universe.world.World")
                || n.equals("com.hypixel.hytale.server.core.universe.world.WorldTicker")) {
                System.err.println("[HyUnit] WARNING: " + n
                    + " was already loaded before the transform was installed.");
            }
        }
        agentInstalled = true;
    }

    /** Boots the server if it is not already running. Idempotent and thread-safe. */
    public static synchronized TestServer boot() {
        if (booted) {
            return instance;
        }
        installAgent();

        Locale.setDefault(Locale.ENGLISH);
        System.setProperty("java.awt.headless", "true");
        System.setProperty("file.encoding", "UTF-8");

        // Boot through LateMain rather than Main, bypassing the early-plugin
        // TransformingClassLoader — the agent already did the transforming. Returns once the
        // universe is ready and the listener is bound.
        LateMain.lateMain(buildArgs());

        booted = true;
        instance = new TestServer();
        return instance;
    }

    /** The running server, booting it if necessary. */
    public static TestServer get() {
        return boot();
    }

    /** Shuts the server down. Note that the server terminates the JVM when it stops. */
    public static void shutdown() {
        // Touching HytaleServer at all initialises it, and its static init reads command-line
        // options that only boot() sets up. A run that never booted must not reach it, or the
        // JVM dies on ExceptionInInitializerError at session close.
        if (!booted) {
            return;
        }
        HytaleServer server = HytaleServer.get();
        if (server != null) {
            server.shutdownServer();
        }
    }

    /**
     * The auth mode the server boots with, from {@code hyunit.authMode}, defaulting to
     * {@code insecure}.
     *
     * <p>Set it to {@code authenticated} when a real client needs to join: a retail client refuses
     * a server in {@code insecure} mode. Simulated players still connect, because
     * {@link net.haro0.hytale.hyunit.auth.BotConnections} admits connections that present its
     * sentinel as a development login.
     *
     * @return the value for {@code --auth-mode}
     */
    public static String authMode() {
        String mode = System.getProperty("hyunit.authMode");
        return mode == null || mode.isBlank() ? "insecure" : mode;
    }

    /**
     * The server's logger levels, from {@code hyunit.serverLog}. The default quietens the server's
     * own chatter — asset loading, chunk timings, login stages — while leaving {@code SOUT} at
     * {@code INFO}, because the server's logger captures {@code System.out} and anything a test
     * prints goes through it.
     *
     * <p>Set it to {@code ALL} to get the full server log back when diagnosing a failure.
     *
     * @return the value for {@code --log}
     */
    public static String logLevels() {
        String levels = System.getProperty("hyunit.serverLog");
        return levels == null || levels.isBlank() ? "WARNING,SOUT:INFO" : levels;
    }

    /**
     * Records that the transform is already installed, so a later {@link #installAgent()} does not
     * add a second transformer.
     *
     * <p>Installing twice makes the JVM reject {@code World} with
     * {@code ClassFormatError: Duplicate field name "worldTicker"}, which is what would otherwise
     * happen when a process launched with {@code -javaagent} also calls {@code installAgent()}.
     */
    static synchronized void markAgentInstalled() {
        agentInstalled = true;
    }

    /** The world started on boot. */
    public TestWorld world() {
        if (defaultWorld == null) {
            defaultWorld = new TestWorld(Universe.get().getDefaultWorld());
        }
        return defaultWorld;
    }

    /**
     * Connects a simulated player and blocks until its entity is live in the world.
     *
     * <p>Joining requires world-thread progress, so this drives ticks when the world is not
     * ticking on its own.
     */
    public TestPlayer join(String username) throws Exception {
        return TestPlayer.join(username);
    }

    public HytaleServer raw() {
        return HytaleServer.get();
    }

    public Universe universe() {
        return Universe.get();
    }

    private static String[] buildArgs() {
        String assets = System.getProperty("hyunit.assets");
        if (assets == null || assets.isBlank()) {
            throw new IllegalStateException("System property 'hyunit.assets' must point at the"
                + " Hytale Assets.zip. The hyunit Gradle plugin sets this; otherwise set it on"
                + " the test JVM.");
        }
        return new String[] {
            // Insecure rather than offline: offline restricts connections to a singleplayer
            // world owner, which caps the server at one player and rejects simulated ones.
            "--auth-mode=" + authMode(),
            "--log=" + logLevels(),
            "--assets=" + assets,
            "--bind=127.0.0.1:" + port(),
            "--allow-op",
            "--disable-sentry",
            "--disable-file-watcher",
        };
    }
}
