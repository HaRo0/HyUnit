package net.haro0.hytale.hyunit.testkit;

import com.hypixel.hytale.LateMain;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import net.haro0.hytale.hyunit.world.WorldTickers;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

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

    // Names, not TestWorlds: the extension removes by name, and holding a wrapper for a world that
    // has been torn down would be a handle to something that no longer accepts tasks.
    private final Set<String> scratchWorlds = new LinkedHashSet<>();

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
     * A world by name, resolved three ways because the engine keeps worlds in three states.
     *
     * <p>A world is in memory, on disk but not loaded, or neither — and the engine's two entry
     * points each throw on one of the others: {@code addWorld} refuses a name that exists on disk,
     * {@code loadWorld} refuses one already loaded. Resolving in order is what makes calling this
     * twice, or after a {@code @FreshServer} fork, do the obvious thing.
     *
     * <p>A world resolved or created here is <strong>permanent</strong>: it outlives the test and is
     * never deleted. Use {@link #createWorld} for scratch space that should not.
     *
     * @param name the world's name
     * @return the world, wrapped for tick control
     */
    public TestWorld world(String name) {
        return new TestWorld(resolve(name, true));
    }

    /**
     * A world that exists only for the current test, removed with its save data afterwards.
     *
     * <p>Registered so {@code HytaleServerExtension} can tear it down. That matters more than it
     * sounds: removing a world takes it out of memory but leaves the directory, and the next attempt
     * to create that name fails with "already exists on disk" — in this JVM and every later run.
     * Worlds created here are marked delete-on-remove so that cannot happen.
     *
     * @param name the world's name
     * @return the world, wrapped for tick control
     */
    public TestWorld createWorld(String name) {
        World created = resolve(name, false);
        created.getWorldConfig().setDeleteOnRemove(true);
        scratchWorlds.add(name);
        return new TestWorld(created);
    }

    /**
     * The names of worlds {@link #createWorld} made and nothing has removed yet.
     *
     * <p>Published because the JUnit extension that tears them down lives in another module. It is
     * the ledger, not a copy: removing a name here is how a caller opts a world out of teardown.
     *
     * @return the live set of scratch world names
     */
    public Set<String> scratchWorlds() {
        return scratchWorlds;
    }

    /**
     * Removes a world, taking its save data with it when {@link #createWorld} made it.
     *
     * <p>Resumes the world first, and that ordering is why this exists as a method rather than as a
     * line at each call site. {@code Universe.removeWorld} drains the world's players through a task
     * posted to that world's <em>own</em> executor and blocks on it with no timeout, and that queue
     * is drained only inside {@code World.tick} — so removing a frozen world wedges rather than
     * waits. Nothing in the engine's signature says so.
     *
     * <p>A removed name leaves the {@link #scratchWorlds()} ledger, so a test that tears its own
     * world down early does not have the JUnit extension try again afterwards.
     *
     * @param name the world's name
     * @return false if a listener refused the removal, in which case the world is still live
     * @throws IllegalStateException if no world by that name is loaded
     */
    public boolean removeWorld(String name) {
        Universe universe = Universe.get();
        World world = universe.getWorld(name);
        if (world == null) {
            throw new IllegalStateException("No world named '" + name + "' is loaded, so there is"
                + " nothing to remove.");
        }
        WorldTickers.of(world).resumeBaseTicks();
        boolean removed = universe.removeWorld(name);
        if (removed) {
            scratchWorlds.remove(name);
        }
        return removed;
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

    /** The mode the listener binds with. Simulated players complete the development login. */
    private static String authMode() {
        String mode = System.getProperty("hyunit.authMode");
        return mode == null || mode.isBlank() ? "insecure" : mode;
    }

    /**
     * Finds or makes a world, covering all three states it can be in.
     *
     * @param name the world's name
     * @param permanent whether an existing world may be returned as-is
     */
    private static World resolve(String name, boolean permanent) {
        Universe universe = Universe.get();
        World loaded = universe.getWorld(name);
        if (loaded != null) {
            if (!permanent) {
                throw new IllegalStateException("A world named '" + name + "' is already loaded, so"
                    + " createWorld would hand back somebody else's world and then delete it."
                    + " Use world(name) to share one deliberately.");
            }
            return loaded;
        }
        try {
            return universe.addWorld(name).join();
        } catch (Exception creationFailed) {
            // addWorld refuses a name that exists on disk; loadWorld is the entry point for that.
            try {
                return universe.loadWorld(name).join();
            } catch (Exception loadFailed) {
                loadFailed.addSuppressed(creationFailed);
                throw new IllegalStateException("Could not create or load a world named '" + name
                    + "'.", loadFailed);
            }
        }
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
