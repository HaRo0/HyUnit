package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.FormattedMessage;
import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.packets.interface_.ServerMessage;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Everything the server has sent this player, reached from {@link TestPlayer#inbox()}.
 *
 * <p>The facades on {@link TestPlayer} put traffic on the wire; this is the other direction. The
 * plain reads — {@link #of}, {@link #messages()}, {@link #names()} — report what has already
 * arrived, and the {@code await} methods block until something does and then <em>return</em> it, so
 * a test asserts on a packet's fields rather than only on its arrival.
 *
 * <p>Reads cover the whole connection, login included, and an {@code await} that matches something
 * already received returns it immediately. That is deliberate: a wait that only looked forward
 * would miss a packet that arrived while the caller was still setting up. When only new traffic
 * counts, take a view of the stream <em>before</em> the action rather than discarding history —
 * every packet is stamped with the moment it arrived, so a view is only a starting point:
 *
 * <pre>{@code
 * Inbox replies = player.inbox().sinceNow();
 * player.chat().say("/mymod hello");
 * String reply = replies.awaitMessage(m -> m.contains("mymod.hello"), Duration.ofSeconds(5));
 * }</pre>
 *
 * <p>Views share the one underlying stream, so {@link TestPlayer#inbox()} still sees everything and
 * any number of views can be open at once.
 *
 * <p>Payloads larger than 64 KiB are not decoded: the asset stream sent during login runs to
 * hundreds of kilobytes per packet and nothing asserts on it. Those still appear in
 * {@link #names()} and in {@link #packets()}, with a null {@link ReceivedPacket#packet()}.
 *
 * <p>The waits poll in real time and never advance the world, which is the same contract as
 * {@link TestWorld#tryAwaitUntil}. On a world under manual control, drive ticks instead and read
 * afterwards: {@code world.stepUntil(() -> player.inbox().has(ToClient.SOME_PACKET), 200)}.
 *
 * <p><b>Arrival is protocol-free; content is not.</b> Naming a packet with a {@link ToClient} token
 * needs no import. Reading a <em>field</em> of one does: a predicate like
 * {@code p -> p.id == 1} puts the protocol type in the caller's own class file even though the
 * signature it is passed to does not mention it. Modelling packet contents is blocked on the same
 * calibration as the generated tooling sends, so this is a stated boundary rather than an oversight.
 */
public final class Inbox {

    private final String owner;
    private final List<ReceivedPacket> log;
    private final int from;

    Inbox(String owner) {
        this(owner, Collections.synchronizedList(new ArrayList<>()), 0);
    }

    private Inbox(String owner, List<ReceivedPacket> log, int from) {
        this.owner = owner;
        this.log = log;
        this.from = from;
    }

    /**
     * A view of the same stream holding only what arrives from now on. Take one before the action
     * whose answer is being waited for.
     *
     * @return a view starting at the current end of the stream
     */
    public Inbox sinceNow() {
        synchronized (log) {
            return new Inbox(owner, log, log.size());
        }
    }

    /**
     * A view of the same stream holding only what arrived at or after {@code when}, which is how a
     * {@link ReceivedPacket#arrivedAt()} read off an earlier packet becomes a starting point.
     *
     * @param when the earliest arrival time the view includes
     * @return a view starting there
     */
    public Inbox since(Instant when) {
        synchronized (log) {
            for (int i = from; i < log.size(); i++) {
                if (!log.get(i).arrivedAt().isBefore(when)) {
                    return new Inbox(owner, log, i);
                }
            }
            return new Inbox(owner, log, log.size());
        }
    }

    /**
     * Every packet in this view with the moment it arrived, decoded or not.
     *
     * @return the received packets, in arrival order
     */
    public List<ReceivedPacket> packets() {
        synchronized (log) {
            return List.copyOf(log.subList(Math.min(from, log.size()), log.size()));
        }
    }

    /**
     * Names of every packet in this view, in order, whether or not it was decoded. Useful when a
     * test fails and the question is what actually arrived.
     *
     * @return the packet names, in arrival order
     */
    public List<String> names() {
        List<String> names = new ArrayList<>();
        for (ReceivedPacket received : packets()) {
            names.add(received.name());
        }
        return names;
    }

/**
     * Every packet of a kind that has arrived.
     *
     * @param <T> the packet type
     * @param token which packet
     * @return the packets, oldest first
     */
    public <T extends Packet> List<T> of(ToClient<T> token) {
        return of(token.type());
    }

    /**
     * Whether a packet of a kind has arrived.
     *
     * @param token which packet
     * @return true when at least one has arrived
     */
    public boolean has(ToClient<?> token) {
        return has(token.type());
    }

    /**
     * The most recent packet of a kind.
     *
     * @param <T> the packet type
     * @param token which packet
     * @return the packet, or empty when none has arrived
     */
    public <T extends Packet> Optional<T> last(ToClient<T> token) {
        return last(token.type());
    }

    /**
     * Waits for a packet of a kind.
     *
     * @param <T> the packet type
     * @param token which packet
     * @param timeout how long to wait
     * @return the packet
     */
    public <T extends Packet> T await(ToClient<T> token, Duration timeout) {
        return await(token.type(), timeout);
    }

    /**
     * Waits for a packet of a kind that also matches.
     *
     * @param <T> the packet type
     * @param token which packet
     * @param match what the packet must satisfy
     * @param timeout how long to wait
     * @return the packet
     */
    public <T extends Packet> T await(ToClient<T> token, Predicate<T> match, Duration timeout) {
        return await(token.type(), match, timeout);
    }

    /**
     * Waits for a number of packets of a kind.
     *
     * @param <T> the packet type
     * @param token which packet
     * @param count how many to wait for
     * @param timeout how long to wait
     * @return the packets, oldest first
     */
    public <T extends Packet> List<T> awaitCount(ToClient<T> token, int count, Duration timeout) {
        return awaitCount(token.type(), count, timeout);
    }

    /**
     * The decoded packets of one type, in order.
     *
     * @param <T> packet type
     * @param type packet class to filter by
     * @return matching packets, in arrival order
     */
    public <T extends Packet> List<T> of(Class<T> type) {
        List<T> matches = new ArrayList<>();
        for (ReceivedPacket received : packets()) {
            if (type.isInstance(received.packet())) {
                matches.add(type.cast(received.packet()));
            }
        }
        return matches;
    }

    /**
     * Text of every {@code ServerMessage} in this view, including command replies, flattened to its
     * translation ids and literal text.
     *
     * @return the message texts, in arrival order
     */
    public List<String> messages() {
        List<String> texts = new ArrayList<>();
        for (ServerMessage message : of(ServerMessage.class)) {
            texts.add(render(message.message));
        }
        return texts;
    }

    /**
     * Whether a packet of {@code type} has arrived in this view.
     *
     * @param type packet class to look for
     * @return true if at least one has been received
     */
    public boolean has(Class<? extends Packet> type) {
        for (ReceivedPacket received : packets()) {
            if (type.isInstance(received.packet())) {
                return true;
            }
        }
        return false;
    }

    /**
     * The most recent packet of {@code type}, which is the server's latest word on whatever it
     * carries.
     *
     * @param <T> packet type
     * @param type packet class to look for
     * @return the last one received, or empty if none has been
     */
    public <T extends Packet> Optional<T> last(Class<T> type) {
        List<T> matches = of(type);
        return matches.isEmpty() ? Optional.empty() : Optional.of(matches.get(matches.size() - 1));
    }

    /**
     * Blocks until a packet of {@code type} has arrived and returns it, so the test can read its
     * fields.
     *
     * @param <T> packet type
     * @param type packet class to wait for
     * @param timeout how long to wait
     * @return the first packet of that type in this view
     * @throws AssertionError if none arrives in time
     */
    public <T extends Packet> T await(Class<T> type, Duration timeout) {
        return await(type, packet -> true, timeout);
    }

    /**
     * Blocks until a packet of {@code type} that satisfies {@code match} has arrived and returns
     * it. Use this when the type alone does not identify the packet being waited on — a reply about
     * one entity among many, a window of a particular kind.
     *
     * @param <T> packet type
     * @param type packet class to wait for
     * @param match what makes a packet of that type the one being waited for
     * @param timeout how long to wait
     * @return the first matching packet
     * @throws AssertionError if none matches in time
     */
    public <T extends Packet> T await(Class<T> type, Predicate<T> match, Duration timeout) {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (true) {
            for (T packet : of(type)) {
                if (match.test(packet)) {
                    return packet;
                }
            }
            if (System.nanoTime() > deadline) {
                throw timedOut(type.getSimpleName(), timeout);
            }
            sleepQuietly();
        }
    }

    /**
     * Blocks until {@code count} packets of {@code type} have arrived and returns them.
     *
     * @param <T> packet type
     * @param type packet class to wait for
     * @param count how many are wanted
     * @param timeout how long to wait
     * @return the first {@code count} packets of that type, in arrival order
     * @throws AssertionError if fewer arrive in time
     */
    public <T extends Packet> List<T> awaitCount(Class<T> type, int count, Duration timeout) {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (true) {
            List<T> matches = of(type);
            if (matches.size() >= count) {
                return List.copyOf(matches.subList(0, count));
            }
            if (System.nanoTime() > deadline) {
                throw timedOut(count + " x " + type.getSimpleName() + " (saw " + matches.size()
                    + ")", timeout);
            }
            sleepQuietly();
        }
    }

    /**
     * Blocks until the server sends a message matching {@code match} and returns its text, which is
     * how a command's reply is read.
     *
     * @param match what makes a message the one being waited for
     * @param timeout how long to wait
     * @return the text of the first matching message
     * @throws AssertionError if none matches in time
     */
    public String awaitMessage(Predicate<String> match, Duration timeout) {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (true) {
            for (String message : messages()) {
                if (match.test(message)) {
                    return message;
                }
            }
            if (System.nanoTime() > deadline) {
                throw new AssertionError("'" + owner + "' received no matching server"
                    + " message within " + timeout + ". messages=" + messages());
            }
            sleepQuietly();
        }
    }

    /** Appends what the recorder read off the connection, stamped with the moment it did. */
    void record(String name, Packet packet) {
        log.add(new ReceivedPacket(name, packet, Instant.now()));
    }

    private AssertionError timedOut(String wanted, Duration timeout) {
        return new AssertionError("'" + owner + "' did not receive " + wanted
            + " within " + timeout + ". received=" + names());
    }

    /** Flattens a server message into its translation ids and literal text. */
    private static String render(FormattedMessage message) {
        if (message == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        if (message.messageId != null) {
            sb.append(message.messageId);
        }
        if (message.rawText != null) {
            sb.append(message.rawText);
        }
        if (message.children != null) {
            for (FormattedMessage child : message.children) {
                sb.append(render(child));
            }
        }
        return sb.toString();
    }

    private static void sleepQuietly() {
        try {
            Thread.sleep(5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while waiting for a packet", e);
        }
    }
}
