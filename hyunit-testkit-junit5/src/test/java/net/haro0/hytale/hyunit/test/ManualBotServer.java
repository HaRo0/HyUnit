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

    private ManualBotServer() {
    }

    /**
     * Boots the server, connects the bots and waits.
     *
     * @param args ignored
     * @throws Exception if the server or a bot fails to start
     */
    public static void main(String[] args) throws Exception {
        TestServer.installAgent();
        TestServer server = TestServer.boot();

        int botCount = Integer.getInteger("hyunit.bots", 1);
        int holdSeconds = Integer.getInteger("hyunit.holdSeconds", 300);

        List<TestPlayer> bots = new ArrayList<>();
        for (int i = 1; i <= botCount; i++) {
            String name = botCount == 1 ? "HyUnitBot" : "HyUnitBot" + i;
            TestPlayer bot = TestPlayer.join(name);
            bots.add(bot);
        }

        System.out.println();
        System.out.println("=================================================================");
        System.out.println(" Server listening on 127.0.0.1:" + TestServer.port());
        System.out.println(" Connect a Hytale client to that address to look at the bots.");
        System.out.println();
        for (TestPlayer bot : bots) {
            Vector3d at = bot.position();
            System.out.printf(" %-12s joined=%-5s at %s%n", bot.username(), bot.isJoined(),
                at == null ? "unknown" : String.format("(%.1f, %.1f, %.1f)", at.x, at.y, at.z));
        }
        System.out.println();
        System.out.println(" Player count reported by the server: " + server.universe().getPlayerCount());
        System.out.println(" Join with a client and the bots will walk a few steps.");
        System.out.println(" Holding for " + holdSeconds + "s. Press Enter to stop early.");
        System.out.println("=================================================================");
        System.out.println();

        java.util.Set<String> botNames = new java.util.HashSet<>();
        for (TestPlayer bot : bots) {
            botNames.add(bot.username());
        }

        // Lets the detect-and-walk flow be exercised without a real client joining.
        TestPlayer simulatedVisitor = null;
        if (Boolean.getBoolean("hyunit.simulateVisitor")) {
            System.out.println("[HyUnit] simulating a visitor instead of waiting for a client.");
            simulatedVisitor = TestPlayer.join("Visitor");
        }

        String visitor = awaitVisitor(server, botNames, holdSeconds);
        if (visitor == null) {
            System.out.println("[HyUnit] nobody else joined; the bots stayed put.");
        } else {
            int delay = Integer.getInteger("hyunit.walkDelaySeconds", 60);
            System.out.println("[HyUnit] '" + visitor + "' joined. Waiting " + delay
                + "s so you can get settled, then the bots walk. Press Enter to skip the wait.");
            countdown(delay);

            System.out.println("[HyUnit] walking the bots now.");
            walkBots(bots);
            System.out.println("[HyUnit] done walking. Holding until the timeout or Enter.");
            waitForInputOrTimeout(30);
        }

        if (simulatedVisitor != null) {
            simulatedVisitor.close();
        }
        for (TestPlayer bot : bots) {
            bot.close();
        }
        System.out.println("[HyUnit] bots disconnected; stopping.");
        TestServer.shutdown();
    }

    /**
     * Polls the universe until a player that is not one of the bots appears.
     *
     * @return that player's username, or null if none joined before the timeout or Enter
     */
    private static String awaitVisitor(TestServer server, java.util.Set<String> botNames,
                                       int seconds) throws Exception {
        long deadline = System.nanoTime() + seconds * 1_000_000_000L;
        while (System.nanoTime() < deadline) {
            for (com.hypixel.hytale.server.core.universe.PlayerRef player : server.universe().getPlayers()) {
                String name = player.getUsername();
                if (name != null && !botNames.contains(name)) {
                    return name;
                }
            }
            if (System.in.available() > 0) {
                System.in.read();
                return null;
            }
            Thread.sleep(250);
        }
        return null;
    }

    /** Counts down, announcing every 10s, and returns early if Enter is pressed. */
    private static void countdown(int seconds) throws Exception {
        for (int remaining = seconds; remaining > 0; remaining--) {
            if (remaining % 10 == 0 || remaining <= 5) {
                System.out.println("   walking in " + remaining + "s...");
            }
            long until = System.nanoTime() + 1_000_000_000L;
            while (System.nanoTime() < until) {
                if (System.in.available() > 0) {
                    System.in.read();
                    System.out.println("   skipping the wait.");
                    return;
                }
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
            System.out.printf(" %s walking from (%.1f, %.1f, %.1f)%n",
                bot.username(), from.x, from.y, from.z);

            bot.walkTo(from.x + 3.0, from.y, from.z, 12);
            Vector3d far = bot.position();
            System.out.printf("   reached (%.1f, %.1f, %.1f) — moved %.2f blocks%n",
                far.x, far.y, far.z, far.distance(from));

            Thread.sleep(600);
            bot.walkTo(from.x, from.y, from.z, 12);
            Vector3d back = bot.position();
            System.out.printf("   returned to (%.1f, %.1f, %.1f)%n", back.x, back.y, back.z);
        }
    }

    private static void waitForInputOrTimeout(int seconds) throws Exception {
        long deadline = System.nanoTime() + seconds * 1_000_000_000L;
        while (System.nanoTime() < deadline) {
            if (System.in.available() > 0) {
                System.in.read();
                return;
            }
            Thread.sleep(200);
        }
    }
}
