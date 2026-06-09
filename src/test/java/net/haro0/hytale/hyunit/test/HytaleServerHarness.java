package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.LateMain;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;
import net.bytebuddy.agent.ByteBuddyAgent;

import java.lang.instrument.Instrumentation;
import java.util.Locale;
import java.util.function.BooleanSupplier;

/**
 * Boots a real Hytale server inside the test JVM and exposes accessors for tests.
 *
 * <p>The server is started once per JVM. Before any server class is loaded we install
 * a {@link HyUnitAgentTransformer} via {@link Instrumentation}, so {@code World} and
 * {@code WorldTicker} are transformed exactly as in production — but on the system
 * classloader, so test code and server code share types.
 */
public final class HytaleServerHarness {

    private static volatile boolean agentInstalled = false;
    private static volatile boolean booted = false;

    private HytaleServerHarness() {
    }

    /**
     * Installs the World/WorldTicker class transform. MUST run before any World or
     * WorldTicker class is loaded — call this as early as possible (the
     * {@link HytaleBootSessionListener} does so at JUnit session open, before the
     * test classes are loaded).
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
                System.err.println("[HyUnit][agent] WARNING: " + n + " already loaded before transform was installed!");
            }
        }
        agentInstalled = true;
    }

    /** Boots the server if it has not been booted yet. Idempotent and thread-safe. */
    public static synchronized void boot() {
        if (booted) {
            return;
        }
        installAgent();

        // Mirror the system properties that com.hypixel.hytale.Main sets.
        Locale.setDefault(Locale.ENGLISH);
        System.setProperty("java.awt.headless", "true");
        System.setProperty("file.encoding", "UTF-8");

        // Boot the server directly through LateMain (bypassing the early-plugin
        // TransformingClassLoader — the agent does the transforming). lateMain
        // returns once boot() has reached "Universe ready" + bind complete.
        LateMain.lateMain(buildArgs());

        booted = true;
    }

    private static String[] buildArgs() {
        String assets = System.getProperty("hyunit.assets");
        if (assets == null || assets.isBlank()) {
            throw new IllegalStateException(
                "System property 'hyunit.assets' must point at the Hytale Assets.zip (set by the test task).");
        }
        return new String[] {
            "--auth-mode=offline",
            "--assets=" + assets,
            "--bind=127.0.0.1:0",
            "--disable-sentry",
            "--disable-file-watcher",
        };
    }

    /** The running server instance. */
    public static HytaleServer server() {
        return HytaleServer.get();
    }

    /** The universe of the running server. */
    public static Universe universe() {
        return Universe.get();
    }

    /** The default world (the one started on boot). */
    public static World defaultWorld() {
        return Universe.get().getDefaultWorld();
    }

    /**
     * The {@link WorldTicker} injected into the given world by the transformer.
     *
     * <p>The {@code worldTicker} field is added at load time, so the compile-time
     * {@code World} type (from HytaleServer.jar) does not declare it — we read it
     * reflectively and return the real, compile-time-known {@link WorldTicker} type.
     */
    public static WorldTicker ticker(World world) {
        try {
            return (WorldTicker) world.getClass().getField("worldTicker").get(world);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(
                "World has no 'worldTicker' field — was the WorldTransformer applied to this JVM?", e);
        }
    }

    /** Shuts the server down. NOTE: this terminates the JVM (server calls System.exit). */
    public static void shutdown() {
        HytaleServer server = HytaleServer.get();
        if (server != null) {
            server.shutdownServer();
        }
    }

    /**
     * Waits until the world's tick counter stops changing for {@code stableMillis}, then
     * returns the stable value. Used to confirm base ticking has actually stopped (and to
     * capture a race-free baseline) before driving manual ticks — {@code WorldTicker}'s
     * control fields are not volatile, so a stop is not observed by the world thread
     * instantly.
     */
    public static long awaitStableTick(World world, long stableMillis, long timeoutMillis) {
        long deadline = System.nanoTime() + timeoutMillis * 1_000_000L;
        long last = world.getTick();
        long stableSinceNanos = System.nanoTime();
        while (true) {
            sleepQuietly(10);
            long now = world.getTick();
            if (now != last) {
                last = now;
                stableSinceNanos = System.nanoTime();
            } else if (System.nanoTime() - stableSinceNanos >= stableMillis * 1_000_000L) {
                return now;
            }
            if (System.nanoTime() > deadline) {
                throw new AssertionError("World tick did not stabilize within " + timeoutMillis
                    + "ms — is base ticking actually stopped?");
            }
        }
    }

    /** Polls {@code condition} until it is true or {@code timeoutMillis} elapses. */
    public static void awaitUntil(BooleanSupplier condition, long timeoutMillis) {
        long deadline = System.nanoTime() + timeoutMillis * 1_000_000L;
        while (!condition.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Condition not met within " + timeoutMillis + "ms");
            }
            sleepQuietly(5);
        }
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while awaiting condition", e);
        }
    }
}
