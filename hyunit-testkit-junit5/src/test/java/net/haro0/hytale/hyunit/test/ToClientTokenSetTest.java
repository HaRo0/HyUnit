package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.protocol.PacketRegistry;
import com.hypixel.hytale.protocol.ToClientPacket;
import net.haro0.hytale.hyunit.testkit.player.ToClient;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Holds the packet tokens to the set of packets this build's server can send.
 *
 * <p>Equality, not a floor, for the reason the to-server coverage guard uses the same shape: a floor
 * says nothing when a packet stops existing, and the tokens are published API. A Hytale update that
 * adds a to-client packet fails here, naming it, rather than leaving a token set that quietly no
 * longer describes the protocol.
 */
class ToClientTokenSetTest {

    /**
     * The number of packets this build's server can send a client. Stated rather than derived so
     * that a change in the count is something a human writes down, the way the to-server surface
     * records its own total.
     */
    private static final int TO_CLIENT_PACKETS = 240;

    @Test
    void theTokensAreExactlyTheToClientPackets() {
        TreeSet<String> registry = new TreeSet<>();
        for (PacketRegistry.PacketInfo info : PacketRegistry.all().values()) {
            if (ToClientPacket.class.isAssignableFrom(info.type())) {
                registry.add(info.type().getName());
            }
        }

        TreeSet<String> tokens = new TreeSet<>();
        for (Field field : ToClient.class.getDeclaredFields()) {
            if (Modifier.isPublic(field.getModifiers()) && Modifier.isStatic(field.getModifiers())) {
                tokens.add(typeOf(field).getName());
            }
        }

        assertEquals(registry, tokens, "The packet tokens no longer name exactly the packets the"
            + " server can send. Run './gradlew :hyunit-testkit-junit5:generateToClientTokens' and"
            + " read the diff.");
    }

    @Test
    void theCountIsTheOneThisBuildRecords() {
        long tokens = java.util.Arrays.stream(ToClient.class.getDeclaredFields())
            .filter(field -> Modifier.isPublic(field.getModifiers())
                && Modifier.isStatic(field.getModifiers()))
            .count();
        assertEquals(TO_CLIENT_PACKETS, tokens,
            "The to-client packet count has changed. That is a protocol change, not a mistake to"
                + " paper over: read the diff before updating this number.");
    }

    private static Class<?> typeOf(Field field) {
        try {
            return ((ToClient<?>) field.get(null)).type();
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
