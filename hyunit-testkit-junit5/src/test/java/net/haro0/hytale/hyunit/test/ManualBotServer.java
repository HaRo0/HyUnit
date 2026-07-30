package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestPlayer;
import net.haro0.hytale.hyunit.testkit.TestServer;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Boots a server with simulated players connected and holds it open, so a spawn can be inspected
 * by hand rather than only through assertions.
 *
 * <p>Run with {@code ./gradlew :hyunit-testkit-junit5:botServer}. Options, as system properties:
 * {@code hyunit.bots} (default 1), {@code hyunit.holdSeconds} (default 300),
 * {@code hyunit.port} (default 25599).
 */
public final class ManualBotServer {

    private static java.io.PrintStream OUT = System.out;

    private ManualBotServer() {
    }

    /**
     * Boots the server with {@code System.out} pointed at a sink, so its startup logging goes
     * nowhere. The server's logger binds to whatever stream is installed when it initialises, so
     * it stays attached to the sink afterwards and stays quiet for the rest of the run — while
     * this class keeps printing to the real stream, captured beforehand.
     *
     * <p>Setting log levels does not achieve this: Hytale's loggers are not registered with
     * {@code java.util.logging}, and its own backend ignored both the {@code --log} option and
     * direct {@code setLevel} calls.
     *
     * @return the booted server
     */
    private static TestServer bootQuietly() {
        if (Boolean.getBoolean("hyunit.serverLogs")) {
            TestServer.installAgent();
            return TestServer.boot();
        }

        java.io.PrintStream realOut = System.out;
        java.io.PrintStream realErr = System.err;
        java.io.PrintStream sink =
            new java.io.PrintStream(java.io.OutputStream.nullOutputStream(), false);
        try {
            System.setOut(sink);
            System.setErr(sink);
            TestServer.installAgent();
            return TestServer.boot();
        } finally {
            System.setOut(realOut);
            System.setErr(realErr);
        }
    }

    /**
     * Boots the server, connects the bots and waits.
     *
     * @param args ignored
     * @throws Exception if the server or a bot fails to start
     */
    public static void main(String[] args) throws Exception {
        // Writes straight to the process's stdout with auto-flush on. Going through System.out
        // would be wrong twice over: the server's logger replaces it during boot, and when the
        // output is a pipe rather than a console it buffers, so periodic progress lines sit
        // unflushed for as long as this class keeps running.
        OUT = new java.io.PrintStream(
            new java.io.FileOutputStream(java.io.FileDescriptor.out), true);

        TestServer server = bootQuietly();

        int botCount = Integer.getInteger("hyunit.bots", 1);
        int holdSeconds = Integer.getInteger("hyunit.holdSeconds", 300);

        String botName = System.getProperty("hyunit.botName", "HyUnitBot");
        String botUuid = System.getProperty("hyunit.botUuid");

        List<TestPlayer> bots = new ArrayList<>();
        for (int i = 1; i <= botCount; i++) {
            String name = botCount == 1 ? botName : botName + i;
            // A fixed uuid only makes sense for a single bot; the rest get their own so the server
            // does not see one player connecting twice.
            TestPlayer bot = botCount == 1 && botUuid != null
                ? TestPlayer.join(name, java.util.UUID.fromString(botUuid))
                : TestPlayer.join(name);
            bots.add(bot);
        }

        OUT.println();
        OUT.println("=================================================================");
        OUT.println(" Server listening on 127.0.0.1:" + TestServer.port());
        OUT.println(" Connect a Hytale client to that address to look at the bots.");
        OUT.println();
        for (TestPlayer bot : bots) {
            Vector3d at = bot.position();
            OUT.printf(" %-12s joined=%-5s at %s%n", bot.username(), bot.isJoined(),
                at == null ? "unknown" : String.format("(%.1f, %.1f, %.1f)", at.x, at.y, at.z));
        }
        OUT.println();
        OUT.println(" Player count reported by the server: " + server.universe().getPlayerCount());
        OUT.println(" Join with a client and the bots will walk a few steps.");
        OUT.println(" Holding for " + holdSeconds + "s.");
        OUT.println("=================================================================");
        OUT.println();

        java.util.Set<String> botNames = new java.util.HashSet<>();
        for (TestPlayer bot : bots) {
            botNames.add(bot.username());
        }

        // Lets the detect-and-walk flow be exercised without a real client joining.
        TestPlayer simulatedVisitor = null;
        if (Boolean.getBoolean("hyunit.simulateVisitor")) {
            OUT.println("[HyUnit] simulating a visitor instead of waiting for a client.");
            simulatedVisitor = TestPlayer.join("Visitor");
        }

        String visitor = awaitVisitor(server, botNames, holdSeconds);
        if (visitor == null) {
            OUT.println("[HyUnit] nobody else joined; the bots stayed put.");
        } else {
            int delay = Integer.getInteger("hyunit.walkDelaySeconds", 60);
            OUT.println("[HyUnit] '" + visitor + "' joined. Waiting " + delay
                + "s so you can get settled, then the bots walk.");
            countdown(delay);

            OUT.println("[HyUnit] walking the bots now.");
            walkBots(bots);
            OUT.println("[HyUnit] done walking. Holding a little longer.");
            holdFor(30);
        }

        if (simulatedVisitor != null) {
            simulatedVisitor.close();
        }
        for (TestPlayer bot : bots) {
            bot.close();
        }
        OUT.println("[HyUnit] bots disconnected; stopping.");
        TestServer.shutdown();
    }

    /**
     * Polls the universe until a player that is not one of the bots appears.
     *
     * @return that player's username, or null if none joined before the timeout
     */
    private static String awaitVisitor(TestServer server, java.util.Set<String> botNames,
                                       int seconds) throws Exception {

        long start = System.nanoTime();
        long deadline = start + seconds * 1_000_000_000L;
        String lastSeen = null;
        long lastReport = 0L;


        OUT.println("[HyUnit] waiting up to " + seconds + "s for a player that is not "
            + botNames);



        while (System.nanoTime() < deadline) {

            java.util.List<String> present = new ArrayList<>();

            for (com.hypixel.hytale.server.core.universe.PlayerRef player : server.universe().getPlayers()) {

                String name = player.getUsername();
                present.add(name == null ? "<null>" : name);

                if (name != null && !botNames.contains(name)) {

                    OUT.println("[HyUnit] visitor detected: '" + name + "' after "
                        + ((System.nanoTime() - start) / 1_000_000_000L) + "s");
                    return name;
                }

            }


            // Report whenever the roster changes, and otherwise every 5s, so a visitor the server
            // never reports is distinguishable from one this loop is failing to notice.
            String snapshot = present.toString();
            long elapsed = (System.nanoTime() - start) / 1_000_000_000L;

            if (!snapshot.equals(lastSeen) || elapsed - lastReport >= 5) {

                OUT.println("[HyUnit] " + elapsed + "s: players known to the server = " + snapshot
                    + " (count=" + server.universe().getPlayerCount() + ")");
                lastSeen = snapshot;
                lastReport = elapsed;
            }

            Thread.sleep(250);

        }
        OUT.println("[HyUnit] no visitor within " + seconds + "s.");
        return null;
    }

    /** Counts down, announcing every 10s, and returns early if Enter is pressed. */
    private static void countdown(int seconds) throws Exception {
        for (int remaining = seconds; remaining > 0; remaining--) {
            if (remaining % 10 == 0 || remaining <= 5) {
                OUT.println("   walking in " + remaining + "s...");
            }
            long until = System.nanoTime() + 1_000_000_000L;
            while (System.nanoTime() < until) {
                Thread.sleep(100);
            }
        }
    }

    /** Walks each bot a few blocks out and back, so the motion is visible to other clients. */
    private static void walkBots(List<TestPlayer> bots) throws Exception {
        for (TestPlayer bot : bots) {
            Vector3d from = bot.position();
            if (from == null) {
                continue;
            }
            OUT.printf(" %s walking from (%.1f, %.1f, %.1f)%n",
                bot.username(), from.x, from.y, from.z);

            bot.walkTo(from.x + 3.0, from.y, from.z, 12);
            Vector3d far = bot.position();
            OUT.printf("   reached (%.1f, %.1f, %.1f) — moved %.2f blocks%n",
                far.x, far.y, far.z, far.distance(from));

            Thread.sleep(600);
            bot.walkTo(from.x, from.y, from.z, 12);
            Vector3d back = bot.position();
            OUT.printf("   returned to (%.1f, %.1f, %.1f)%n", back.x, back.y, back.z);
        }
    }

    private static void holdFor(int seconds) throws Exception {
        Thread.sleep(seconds * 1000L);
    }
}
