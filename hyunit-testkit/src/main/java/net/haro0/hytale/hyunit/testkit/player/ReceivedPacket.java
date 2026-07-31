package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.Packet;

import java.time.Instant;

/**
 * One packet the server sent, with the moment it arrived.
 *
 * <p>The arrival time is what lets a test wait for something <em>new</em> without discarding what
 * came before: {@link Inbox#sinceNow()} and {@link Inbox#since(Instant)} return a view of the same
 * stream that starts here rather than at the connection's first packet.
 *
 * @param name the packet's registered name, or a placeholder when the id is unknown or the payload
 *     could not be decoded
 * @param packet the decoded packet, or null when the payload was too large to decode or decoding
 *     failed
 * @param arrivedAt when the testkit read it off the connection
 */
public record ReceivedPacket(String name, Packet packet, Instant arrivedAt) {

    /** Whether the payload was decoded, which is false for the oversized ones the login streams. */
    public boolean decoded() {
        return packet != null;
    }
}
