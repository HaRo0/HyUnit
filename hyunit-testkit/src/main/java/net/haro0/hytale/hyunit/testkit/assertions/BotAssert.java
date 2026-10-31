package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.packets.world.BlockDamageCmd;
import com.hypixel.hytale.protocol.packets.world.UpdateBlockDamage;
import com.hypixel.hytale.protocol.packets.world.UpdateBlockDamages;
import net.haro0.hytale.hyunit.testkit.player.Inbox;
import net.haro0.hytale.hyunit.testkit.player.ReceivedPacket;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.player.ToClient;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Assertions about what a simulated player received, reached from
 * {@link HyUnitAssertions#assertOnBot(TestPlayer)}.
 *
 * <p>The counterpart to {@link HyUnitAssertions#assertOnServer(TestPlayer)}, and deliberately a
 * separate entry: this is the bot's belief, which is what a real client would have to act on, while
 * the other is what the server holds regardless. Assert on what the server did; assert here when
 * the traffic itself is the behaviour under test — a command's reply, a kick, a window the server
 * opens.
 *
 * <p>Reads cover the whole connection, login included, and they outlive it: the inbox keeps
 * everything received before a disconnect, so asserting on what arrived before a kick is exactly
 * what this is for. Narrow with {@link #sinceNow()} or {@link #since} when only new traffic counts.
 *
 * <p>Nothing here advances the world. A server only produces traffic while its world ticks, so on a
 * frozen world these can only report what already arrived.
 *
 * <p>Waiting follows the same rule as the rest of the layer: positive assertions poll until they
 * hold or the timeout expires, five seconds by default, and negative ones are evaluated exactly
 * once and never waited on.
 */
public final class BotAssert {

    private final TestPlayer player;
    private final PlayerCheck check;
    private Inbox view;

    BotAssert(TestPlayer player) {
        this.player = player;
        this.check = new PlayerCheck(player, this::state);
        this.view = player.inbox();
    }

    /**
     * Narrows to what arrived at or after {@code when}, which is how a
     * {@code ReceivedPacket.arrivedAt()} read off an earlier packet becomes a starting point.
     *
     * @param when the earliest arrival time this assertion considers
     * @return this
     */
    public BotAssert since(Instant when) {
        check.modifier(".since");
        if (when == null) {
            throw new IllegalArgumentException("when is null");
        }
        this.view = player.inbox().since(when);
        return this;
    }

    /**
     * Narrows to what arrives from now on.
     *
     * <p>Only useful when the traffic being waited for has not been sent yet, which on a fluent
     * chain means the action came first: {@code player.chat().say("/ping");
     * assertOnBot(player).sinceNow().message(...)} would discard the very reply it is waiting for
     * if the server were quick. Take {@code player.inbox().sinceNow()} before the action when that
     * race matters.
     *
     * @return this
     */
    public BotAssert sinceNow() {
        check.modifier(".sinceNow");
        this.view = player.inbox().sinceNow();
        return this;
    }

    /**
     * Polls for up to {@code timeout} instead of the default five seconds.
     *
     * <p>Rejected by negative assertions, which take one snapshot and would pass trivially however
     * long the caller was willing to wait. Use {@link #after} to settle first.
     *
     * @param timeout how long a positive assertion may keep polling
     * @return this
     */
    public BotAssert within(Duration timeout) {
        check.within(timeout);
        return this;
    }

    /**
     * Waits {@code settle} and then looks exactly once, whatever the assertion's polarity.
     *
     * <p>This is how "the server never sent one" is asserted honestly: give it time to send one,
     * then look.
     *
     * @param settle how long to wait before looking
     * @return this
     */
    public BotAssert after(Duration settle) {
        check.after(settle);
        return this;
    }

/**
     * Asserts a packet of a kind arrived, waiting for it.
     *
     * @param token which packet
     * @return this
     */
    public BotAssert received(ToClient<?> token) {
        return received(token.type());
    }

    /**
     * Asserts exactly this many packets of a kind arrived. Evaluated once.
     *
     * @param token which packet
     * @param expected how many
     * @return this
     */
    public BotAssert receivedExactly(ToClient<?> token, int expected) {
        return receivedExactly(token.type(), expected);
    }

    /**
     * Asserts no packet of a kind arrived. Evaluated once.
     *
     * @param token which packet
     * @return this
     */
    public BotAssert neverReceived(ToClient<?> token) {
        return neverReceived(token.type());
    }

    /**
     * Asserts a packet of a kind arrived and satisfies a predicate, waiting for it.
     *
     * <p>The predicate's parameter is typed from the token, so a test names no protocol type to
     * write one. Reading a <em>field</em> of the packet inside it is another matter: that is the
     * boundary this facade does not close.
     *
     * @param <T> the packet type
     * @param token which packet
     * @param match what the packet must satisfy
     * @return this
     */
    public <T extends Packet> BotAssert received(ToClient<T> token, Predicate<T> match) {
        return received(token.type(), match);
    }

    /**
     * The most recent packet of a kind, for asserting on further.
     *
     * @param <T> the packet type
     * @param token which packet
     * @return an assertion over that packet
     */
    public <T extends Packet> PacketAssert<T> lastReceived(ToClient<T> token) {
        return lastReceived(token.type());
    }

    /**
     * Asserts a packet of this type arrived, waiting for one.
     *
     * @param type the packet class to look for
     * @return this
     */
    public BotAssert received(Class<? extends Packet> type) {
        check.subjectChosen();
        requireType(type);
        check.expect(this::observe, packets -> count(packets, type) > 0,
            "Expected '" + player.username() + "' to have received a " + type.getSimpleName() + ".",
            packets -> arrived(count(packets, type)));
        return this;
    }

    /**
     * Asserts exactly this many packets of this type arrived, waiting for the count to reach it.
     *
     * @param type the packet class to count
     * @param expected how many must have arrived, which cannot be zero
     * @return this
     */
    public BotAssert receivedExactly(Class<? extends Packet> type, int expected) {
        check.subjectChosen();
        requireType(type);
        if (expected == 0) {
            throw new IllegalArgumentException("receivedExactly(" + type.getSimpleName() + ", 0) is"
                + " an absence wearing an equality, and waiting for it would pass on the first look"
                + " while the packet was still in flight. Use .neverReceived().");
        }
        if (expected < 0) {
            throw new IllegalArgumentException("receivedExactly(" + type.getSimpleName() + ", "
                + expected + ") is not a count.");
        }
        check.expect(this::observe, packets -> count(packets, type) == expected,
            "Expected '" + player.username() + "' to have received exactly " + expected + " x "
                + type.getSimpleName() + ".",
            packets -> arrived(count(packets, type)));
        return this;
    }

    /**
     * Asserts no packet of this type arrived, evaluated once and never waited on.
     *
     * @param type the packet class that must not have arrived
     * @return this
     */
    public BotAssert neverReceived(Class<? extends Packet> type) {
        check.subjectChosen();
        requireType(type);
        check.expectOnce(".neverReceived()", this::observe, packets -> count(packets, type) == 0,
            "Expected '" + player.username() + "' never to have received a "
                + type.getSimpleName() + ".",
            packets -> arrived(count(packets, type)));
        return this;
    }

    /**
     * Asserts a packet of this type that satisfies {@code match} arrived, waiting for one.
     *
     * <p>Use this when the type alone does not identify the packet — a reply about one entity among
     * many, a window of a particular kind.
     *
     * @param <T> the packet type
     * @param type the packet class to look for
     * @param match what makes a packet of that type the one being waited for
     * @return this
     */
    public <T extends Packet> BotAssert received(Class<T> type, Predicate<T> match) {
        check.subjectChosen();
        requireType(type);
        if (match == null) {
            throw new IllegalArgumentException("match is null");
        }
        check.expect(this::observe, packets -> !matching(packets, type, match).isEmpty(),
            "Expected '" + player.username() + "' to have received a " + type.getSimpleName()
                + " matching the condition.",
            packets -> {
                int total = count(packets, type);
                return total == 0 ? arrived(0) : total + " arrived, none of them matching.";
            });
        return this;
    }

    /**
     * Asserts the server told this bot that a particular block took damage, waiting for it to be
     * told.
     *
     * <p>The generic {@code received(ToClient.UPDATE_BLOCK_DAMAGE)} says only that <em>something</em>
     * was damaged; reading which block would put the protocol's own position type in the caller's
     * class file. This matches the position without that.
     *
     * <p>The server sends one block's change as {@code UpdateBlockDamage} and several changes in one
     * section, or a damaged section a bot has just loaded, as {@code UpdateBlockDamages}. Both are
     * read here, so how the server happened to batch a tick does not decide the outcome.
     *
     * <p>Only bots whose chunk tracker holds that chunk are told, which is what makes the negative
     * form worth having: a bot too far away hearing about a break is a bug, and so is a bot nearby
     * hearing nothing.
     *
     * @param x the block x
     * @param y the block y
     * @param z the block z
     * @return this
     */
    public BotAssert receivedBlockDamage(int x, int y, int z) {
        check.subjectChosen();
        check.expect(this::observe,
            packets -> damageReports(packets).stream().anyMatch(at(x, y, z)),
            "Expected '" + player.username() + "' to have been told the block at (" + x + ", " + y
                + ", " + z + ") took damage.",
            packets -> describeDamage(packets, x, y, z));
        return this;
    }

    /**
     * Asserts the server told this bot how much health a particular block has left, waiting for it
     * to be told.
     *
     * <p><strong>The packet's field is called {@code damage} and carries health.</strong> The server
     * builds it from {@code BlockHealth.getHealth()}, so the value runs from {@code 1.0} pristine
     * down to {@code 0}, the same direction as
     * {@code assertOnServer(world).block(x, y, z).healthIs(...)}. This parameter is named for what
     * the number means rather than for what the wire calls it.
     *
     * @param x the block x
     * @param y the block y
     * @param z the block z
     * @param health the health the bot must have been told the block has left
     * @param tolerance how far off still counts, which must not be negative
     * @return this
     */
    public BotAssert receivedBlockDamage(int x, int y, int z, double health, double tolerance) {
        check.subjectChosen();
        if (tolerance < 0) {
            throw new IllegalArgumentException("receivedBlockDamage(..., " + health + ", "
                + tolerance + ") has a negative tolerance, which no value can be within.");
        }
        Predicate<DamageReport> match =
            at(x, y, z).and(report -> Math.abs(report.health() - health) <= tolerance);
        check.expect(this::observe,
            packets -> damageReports(packets).stream().anyMatch(match),
            "Expected '" + player.username() + "' to have been told the block at (" + x + ", " + y
                + ", " + z + ") has " + health + " health left (±" + tolerance + ").",
            packets -> describeDamage(packets, x, y, z));
        return this;
    }

    /**
     * Asserts the server never told this bot that a particular block took damage, evaluated once
     * and never waited on.
     *
     * @param x the block x
     * @param y the block y
     * @param z the block z
     * @return this
     */
    public BotAssert neverReceivedBlockDamage(int x, int y, int z) {
        check.subjectChosen();
        check.expectOnce(".neverReceivedBlockDamage()", this::observe,
            packets -> damageReports(packets).stream().noneMatch(at(x, y, z)),
            "Expected '" + player.username() + "' never to have been told the block at (" + x + ", "
                + y + ", " + z + ") took damage.",
            packets -> describeDamage(packets, x, y, z));
        return this;
    }

    /**
     * Asserts the server sent a message matching {@code match}, waiting for one. This is how a
     * command's reply is asserted on.
     *
     * @param match what makes a message the one being waited for
     * @return this
     */
    public BotAssert message(Predicate<String> match) {
        check.subjectChosen();
        requireMatch(match);
        check.expect(this::messages, messages -> messages.stream().anyMatch(match),
            "Expected '" + player.username() + "' to have received a matching server message.",
            BotAssert::describe);
        return this;
    }

    /**
     * Asserts the server sent no message matching {@code match}, evaluated once and never waited
     * on.
     *
     * @param match what a message must not match
     * @return this
     */
    public BotAssert noMessage(Predicate<String> match) {
        check.subjectChosen();
        requireMatch(match);
        check.expectOnce(".noMessage()", this::messages,
            messages -> messages.stream().noneMatch(match),
            "Expected '" + player.username() + "' to have received no matching server message.",
            messages -> "Matched: " + messages.stream().filter(match).toList() + ".");
        return this;
    }

    /**
     * Narrows to the most recent packet of this type, which is the server's latest word on whatever
     * it carries.
     *
     * @param <T> the packet type
     * @param type the packet class to look for
     * @return assertions about that packet
     */
    public <T extends Packet> PacketAssert<T> lastReceived(Class<T> type) {
        check.subjectChosen();
        requireType(type);
        return new PacketAssert<>(check, player, view, type);
    }

    private List<ReceivedPacket> observe() {
        return view.packets();
    }

    private List<String> messages() {
        return view.messages();
    }

    private String state() {
        return "[player '" + player.username() + "' connected=" + player.isConnected()
            + ", received=" + view.names() + "]";
    }

    private static void requireType(Class<? extends Packet> type) {
        if (type == null) {
            throw new IllegalArgumentException("type is null");
        }
    }

    private static void requireMatch(Predicate<String> match) {
        if (match == null) {
            throw new IllegalArgumentException("match is null");
        }
    }

    private static int count(List<ReceivedPacket> packets, Class<? extends Packet> type) {
        int found = 0;
        for (ReceivedPacket received : packets) {
            if (type.isInstance(received.packet())) {
                found++;
            }
        }
        return found;
    }

    private static <T extends Packet> List<T> matching(List<ReceivedPacket> packets, Class<T> type,
                                                       Predicate<T> match) {
        List<T> found = new ArrayList<>();
        for (ReceivedPacket received : packets) {
            if (type.isInstance(received.packet())) {
                T packet = type.cast(received.packet());
                if (match.test(packet)) {
                    found.add(packet);
                }
            }
        }
        return found;
    }

    private static String arrived(int count) {
        return count == 0 ? "None arrived." : count + " arrived.";
    }

    private static Predicate<DamageReport> at(int x, int y, int z) {
        return report -> report.x() == x && report.y() == y && report.z() == z;
    }

    /**
     * Every block health the bot was told, flattened out of both damage packets. The batched form
     * names its section and addresses each block by its index inside it, decoded the way the
     * server's {@code BlockHealthSystems} encoded it.
     */
    private static List<DamageReport> damageReports(List<ReceivedPacket> packets) {
        List<DamageReport> reports = new ArrayList<>();
        for (ReceivedPacket received : packets) {
            if (received.packet() instanceof UpdateBlockDamage single
                    && single.blockPosition != null) {
                reports.add(new DamageReport(single.blockPosition.x, single.blockPosition.y,
                    single.blockPosition.z, single.damage));
            } else if (received.packet() instanceof UpdateBlockDamages batch) {
                for (BlockDamageCmd cmd : batch.cmds) {
                    int index = Short.toUnsignedInt(cmd.index);
                    reports.add(new DamageReport(
                        ChunkUtil.minBlock(batch.x) + ChunkUtil.xFromIndex(index),
                        ChunkUtil.minBlock(batch.y) + ChunkUtil.yFromIndex(index),
                        ChunkUtil.minBlock(batch.z) + ChunkUtil.zFromIndex(index),
                        cmd.damage));
                }
            }
        }
        return reports;
    }

    private static String describeDamage(List<ReceivedPacket> packets, int x, int y, int z) {
        List<DamageReport> all = damageReports(packets);
        if (all.isEmpty()) {
            return "It was told about no block damage at all.";
        }
        List<DamageReport> here = all.stream().filter(at(x, y, z)).toList();
        if (here.isEmpty()) {
            return "It was told about " + all.size() + " other block(s), none at (" + x + ", " + y
                + ", " + z + ").";
        }
        StringBuilder healths = new StringBuilder();
        for (DamageReport report : here) {
            healths.append(healths.isEmpty() ? "" : ", ").append(report.health());
        }
        return "It was told that block has health " + healths + ".";
    }

    private static String describe(List<String> messages) {
        return messages.isEmpty()
            ? "No server message arrived at all."
            : "The messages were " + messages + ".";
    }

    private record DamageReport(int x, int y, int z, float health) {
    }
}
