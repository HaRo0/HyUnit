package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.InstantData;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Covers the timestamp conversion on both sides of a keepalive, including the null a ping may carry.
 *
 * <p>Sits in {@code testkit.player} to reach the package-private converters, the same reason
 * {@code InboxTest} does.
 *
 * <p>The null case needs its own test rather than riding on the live suite. {@code Ping.time} is
 * nullable on the wire, and {@code TestPlayer} answers every keepalive automatically, so a converter
 * that threw on null would be swallowed by the best-effort catch around the reply and show up only
 * as a bot that quietly stopped answering. If this server build always populates the field, the full
 * suite is green and the branch never runs.
 */
class InstantMappingTest {

    @Test
    void aTimestampSurvivesBothDirections() {
        Instant original = Instant.ofEpochSecond(1_722_500_000L, 123_456_789);
        Instant round = BotSession.fromProtocol(BotSession.toProtocol(original));
        assertEquals(original, round, "The timestamp changed on the way through the wire form.");
        assertEquals(123_456_789, round.getNano(), "Sub-second precision was lost.");
    }

    @Test
    void theWireFormCarriesTheEnginesOwnFields() {
        InstantData wire = BotSession.toProtocol(Instant.ofEpochSecond(42, 7));
        assertEquals(42, wire.seconds);
        assertEquals(7, wire.nanos);
    }

    @Test
    void nullIsCarriedThroughRatherThanDefaulted() {
        assertNull(BotSession.toProtocol((Instant) null),
            "An absent instant must stay absent: inventing one puts a value on the wire that no"
                + " recording shows.");
        assertNull(BotSession.fromProtocol((InstantData) null),
            "A ping that carried no timestamp must read back as no timestamp, not as the epoch.");
    }
}
