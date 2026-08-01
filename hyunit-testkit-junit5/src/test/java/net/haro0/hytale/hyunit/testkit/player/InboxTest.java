package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.FormattedMessage;
import com.hypixel.hytale.protocol.packets.connection.Ping;
import com.hypixel.hytale.protocol.packets.interface_.ServerMessage;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the inbound half of a simulated player without one: {@link Inbox} is fed by the connection
 * recorder but is otherwise plain, so its waiting and windowing can be exercised server-free.
 *
 * <p>What matters here is that a wait <em>returns</em> the packet and that a view taken before an
 * action does not see what came before it. Both are what stop a test from having to discard the
 * connection's history to ask a second question.
 */
class InboxTest {

    @Test
    void awaitReturnsThePacketItselfSoItsFieldsCanBeRead() {
        Inbox inbox = new Inbox("Tester");
        Ping ping = ping(7);
        inbox.record("Ping", ping);

        assertSame(ping, inbox.await(Ping.class, Duration.ofMillis(50)),
            "await must hand back the packet, not merely report that one arrived");
        assertEquals(7, inbox.await(Ping.class, Duration.ofMillis(50)).id);
    }

    @Test
    void awaitBlocksUntilThePacketArrives() throws Exception {
        Inbox inbox = new Inbox("Tester");
        Ping late = ping(1);

        Thread delivery = new Thread(() -> {
            sleep(100);
            inbox.record("Ping", late);
        });
        delivery.start();
        try {
            assertSame(late, inbox.await(Ping.class, Duration.ofSeconds(10)));
        } finally {
            delivery.join();
        }
    }

    @Test
    void awaitNamesWhatDidArriveWhenNothingMatches() {
        Inbox inbox = new Inbox("Tester");
        inbox.record("JoinWorld", null);

        AssertionError failure = assertThrows(AssertionError.class,
            () -> inbox.await(Ping.class, Duration.ofMillis(20)));
        assertTrue(failure.getMessage().contains("JoinWorld"),
            "a timeout must say what did arrive, or it cannot be diagnosed: "
                + failure.getMessage());
        assertTrue(failure.getMessage().contains("Tester"),
            "a timeout must name the player it happened to: " + failure.getMessage());
    }

    @Test
    void aPredicatePicksOneOfSeveralPacketsOfTheSameType() {
        Inbox inbox = new Inbox("Tester");
        inbox.record("Ping", ping(1));
        Ping wanted = ping(2);
        inbox.record("Ping", wanted);

        assertSame(wanted, inbox.await(ToClient.PING, p -> p.id == 2, Duration.ofMillis(50)));
    }

    @Test
    void aViewTakenNowIgnoresEverythingBeforeItButSharesTheStream() {
        Inbox inbox = new Inbox("Tester");
        inbox.record("Ping", ping(1));

        Inbox next = inbox.sinceNow();
        assertFalse(next.has(Ping.class), "a view taken now must start empty");
        assertTrue(inbox.has(ToClient.PING), "taking a view must not discard the player's history");

        Ping second = ping(2);
        inbox.record("Ping", second);

        assertSame(second, next.await(Ping.class, Duration.ofMillis(50)),
            "a view must see what arrives after it was taken");
        assertEquals(2, inbox.of(Ping.class).size(),
            "the player's own inbox still sees both");
    }

    @Test
    void aViewFromAnArrivalTimeStartsAtThePacketThatCarriedIt() {
        Inbox inbox = new Inbox("Tester");
        inbox.record("Ping", ping(1));
        sleep(5);
        inbox.record("Ping", ping(2));

        Instant secondArrival = inbox.packets().get(1).arrivedAt();
        List<Ping> from = inbox.since(secondArrival).of(Ping.class);

        assertEquals(1, from.size(), "the view starts at the packet that arrived then");
        assertEquals(2, from.get(0).id);
    }

    @Test
    void everyPacketIsStampedInArrivalOrder() {
        Inbox inbox = new Inbox("Tester");
        Instant before = Instant.now();
        inbox.record("Ping", ping(1));
        sleep(5);
        inbox.record("Ping", ping(2));

        List<ReceivedPacket> stamped = inbox.packets();
        assertEquals(2, stamped.size());
        assertFalse(stamped.get(0).arrivedAt().isBefore(before));
        assertFalse(stamped.get(1).arrivedAt().isBefore(stamped.get(0).arrivedAt()),
            "arrival times must not go backwards");
    }

    @Test
    void anUndecodedPayloadIsCountedByNameOnly() {
        Inbox inbox = new Inbox("Tester");
        inbox.record("AssetData", null);

        assertEquals(List.of("AssetData"), inbox.names(),
            "a payload too large to decode still has to show up when a test asks what arrived");
        assertNotNull(inbox.packets().get(0).arrivedAt());
        assertFalse(inbox.packets().get(0).decoded());
        assertTrue(inbox.of(Ping.class).isEmpty());
    }

    @Test
    void serverMessagesAreFlattenedToTheirIdsAndText() {
        Inbox inbox = new Inbox("Tester");
        inbox.record("ServerMessage", message("mymod.hello.success"));

        assertEquals(List.of("mymod.hello.success"), inbox.messages());
        assertEquals("mymod.hello.success",
            inbox.awaitMessage(text -> text.startsWith("mymod."), Duration.ofMillis(50)));
    }

    @Test
    void awaitCountWaitsForAsManyAsWereAskedFor() {
        Inbox inbox = new Inbox("Tester");
        inbox.record("Ping", ping(1));

        assertThrows(AssertionError.class,
            () -> inbox.awaitCount(Ping.class, 2, Duration.ofMillis(20)));

        inbox.record("Ping", ping(2));
        List<Ping> both = inbox.awaitCount(Ping.class, 2, Duration.ofMillis(50));
        assertEquals(List.of(1, 2), List.of(both.get(0).id, both.get(1).id));
    }

    @Test
    void theLastPacketOfATypeIsTheServersLatestWord() {
        Inbox inbox = new Inbox("Tester");
        inbox.record("Ping", ping(1));
        inbox.record("Ping", ping(2));

        assertEquals(2, inbox.last(Ping.class).orElseThrow().id);
        assertTrue(inbox.last(ServerMessage.class).isEmpty());
    }

    private static Ping ping(int id) {
        Ping ping = new Ping();
        ping.id = id;
        return ping;
    }

    private static ServerMessage message(String messageId) {
        FormattedMessage text = new FormattedMessage();
        text.messageId = messageId;
        ServerMessage packet = new ServerMessage();
        packet.message = text;
        return packet;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
