package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.protocol.Packet;
import net.haro0.hytale.hyunit.testkit.player.Inbox;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;

import java.util.function.Predicate;

/**
 * Assertions about the most recent packet of one type, reached from
 * {@link BotAssert#lastReceived}.
 *
 * <p>The last one rather than any one, because a server that sends several of a type is correcting
 * itself: an inventory update superseded by another, a position the server revised. The latest is
 * the one a real client would be acting on.
 *
 * <p><b>Arrival is protocol-free; content is not.</b> Reaching this assertion names no protocol
 * type, but reading a field of the packet inside {@code satisfies} does — it puts that type in the
 * caller's own class file. Modelling packet contents is blocked on the same calibration as the
 * generated tooling sends, so this is a stated boundary rather than an oversight.
 *
 * @param <T> the packet type being read
 */
public final class PacketAssert<T extends Packet> {

    private final PlayerCheck check;
    private final TestPlayer player;
    private final Inbox view;
    private final Class<T> type;

    PacketAssert(PlayerCheck check, TestPlayer player, Inbox view, Class<T> type) {
        this.check = check;
        this.player = player;
        this.view = view;
        this.type = type;
    }

    /**
     * Asserts one arrived and the condition accepts the latest of them, waiting for both.
     *
     * @param condition what the packet must satisfy
     * @return this
     */
    public PacketAssert<T> satisfies(Predicate<T> condition) {
        if (condition == null) {
            throw new IllegalArgumentException("condition is null");
        }
        check.expect(this::observe,
            packet -> packet != null && condition.test(packet),
            "Expected the last " + type.getSimpleName() + " '" + player.username() + "' received to"
                + " satisfy the condition.",
            packet -> packet == null
                ? "None arrived."
                : "The condition rejected " + packet + ".");
        return this;
    }

    private T observe() {
        return view.last(type).orElse(null);
    }
}
