package net.haro0.hytale.hyunit.testkit;

import com.hypixel.hytale.LateMain;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.universe.Universe;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;

import java.util.Locale;

/**
 * A real Hytale server running inside the test JVM.
 *
 * <p>One server exists per JVM. Before any server class loads, the {@code World}/
 * {@code WorldTicker} transform is installed by the agent at JVM startup, so the same
 * bytecode rewrite used in production applies here — but on the system classloader, which is
 * what lets test code and server code share types.
 *
 * <p>This type has no test-framework dependency. Under JUnit 5 the
 * {@code hyunit-testkit-junit5} artifact boots automatically; every runner must launch with
 * {@code -javaagent:hyunit-testkit.jar}, which the Gradle plugin passes for you.
 */
public final class TestServer {

    static final String MISSING_AGENT = "HyUnit's agent did not run, so World was never"
        + " rewritten and tick control cannot work. Launch the test JVM with"
        + " -javaagent:hyunit-testkit.jar. The hyunit Gradle plugin adds it to the hyunitTest"
        + " task; without the plugin, add it to the test task's jvmArgs. It cannot be installed"
        + " later: the transform adds a field, and a class the JVM has already defined cannot"
        + " gain one.";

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
     * Checks that the JVM was launched with the agent, and fails with an actionable message if it
     * was not.
     *
     * <p>Nothing is installed here. The transform adds a field to {@code World}, and a field cannot
     * be added to a class the JVM has already defined, so the only reliable moment is the agent's
     * {@code premain} — before any application class has loaded. By the time a test could call
     * this, that moment may already have passed, and a check that says so beats an install that
     * silently arrives too late.
     *
     * @throws IllegalStateException if the agent did not run
     */
    public static synchronized void requireAgent() {
        if (!agentInstalled) {
            throw new IllegalStateException(MISSING_AGENT);
        }
    }

    /** Boots the server if it is not already running. Idempotent and thread-safe. */
    public static synchronized TestServer boot() {
        if (booted) {
            return instance;
        }
        requireAgent();

        Locale.setDefault(Locale.ENGLISH);
        System.setProperty("java.awt.headless", "true");
        System.setProperty("file.encoding", "UTF-8");

        // Boot through LateMain rather than Main, bypassing the early-plugin
        // TransformingClassLoader: it defines the classes it rewrites, so its World is a different
        // type from the one a test names, and Main itself crosses that boundary by reflection.
        // Instrumentation rewrites in place, which is what keeps test and server types shared.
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
     * Records that the agent ran. Called from {@code premain}, and the only thing that lets
     * {@link #requireAgent()} pass.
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

    /**
     * The server itself, for the things this class does not model.
     *
     * <p>An escape hatch, and named to say so: everything reached through it is Hytale's own API,
     * not HyUnit's, and nothing here promises it will keep working across a Hytale update.
     *
     * @return the running server
     */
    public HytaleServer raw() {
        return HytaleServer.get();
    }

    /**
     * The universe, which is where worlds and the server's record of each player live.
     *
     * <p>The same escape hatch as {@link #raw()}, one level in. Prefer {@link #world()} for the
     * default world and {@code player.onServer()} for what the server holds about a player.
     *
     * @return the universe, or null before the server has booted one
     */
    public Universe universe() {
        return Universe.get();
    }

    /** The mode the listener binds with. Simulated players complete the development login. */
    private static String authMode() {
        String mode = System.getProperty("hyunit.authMode");
        return mode == null || mode.isBlank() ? "insecure" : mode;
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
            "--assets=" + assets,
            "--bind=127.0.0.1:" + port(),
            "--allow-op",
            "--disable-sentry",
            "--disable-file-watcher",
        };
    }
}
