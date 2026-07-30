package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.PacketRegistry;
import com.hypixel.hytale.protocol.ToServerPacket;
import net.haro0.hytale.hyunit.testkit.Sends;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Derives protocol coverage from {@code PacketRegistry} rather than a hand-kept list, so a Hytale
 * update that changes the packet set fails here and nowhere else.
 */
class ToServerCoverageTest {

    /**
     * How many packets the server accepts on this build. Not a target — a fact the registry is
     * asserted against, so a Hytale update is reported as a change to the protocol rather than as
     * a mysterious coverage shift.
     */
    private static final int TO_SERVER_PACKETS = 123;

    /**
     * How many of those the testkit has a typed send for. A floor, raised deliberately as steps
     * land; it may never fall, and it is never asserted as an equality until the surface is
     * complete.
     */
    private static final int COVERED_FLOOR = 103;

    @Test
    void theServerAcceptsExactlyTheKnownPacketSet() {
        assertEquals(TO_SERVER_PACKETS, toServerPackets().size(),
            "The set of packets the server accepts has changed. Re-read the protocol, then update"
                + " TO_SERVER_PACKETS and the sends that reference the affected packets.");
    }

    @Test
    void everyCoveredPacketIsReachableThroughATypedSend() {
        Set<String> covered = new TreeSet<>();
        Set<Class<? extends Packet>> known = toServerPackets();

        for (Class<?> type : GuardPaths.publishedClasses()) {
            for (Method method : type.getDeclaredMethods()) {
                if (!Modifier.isPublic(method.getModifiers())) {
                    continue;
                }
                Sends sends = method.getAnnotation(Sends.class);
                if (sends != null) {
                    for (Class<? extends Packet> packet : sends.value()) {
                        assertTrue(known.contains(packet),
                            method + " declares it sends " + packet.getSimpleName()
                                + ", which the server does not accept.");
                        covered.add(packet.getName());
                    }
                }
                for (Class<?> parameter : method.getParameterTypes()) {
                    if (known.contains(parameter)) {
                        covered.add(parameter.getName());
                    }
                }
            }
        }

        assertTrue(covered.size() >= COVERED_FLOOR,
            "Typed sends cover " + covered.size() + " to-server packets, below the floor of "
                + COVERED_FLOOR + ". Coverage may only rise. Covered: " + covered);
    }

    @SuppressWarnings("unchecked")
    private static Set<Class<? extends Packet>> toServerPackets() {
        Set<Class<? extends Packet>> types = new java.util.LinkedHashSet<>();
        List<PacketRegistry.PacketInfo> all = List.copyOf(PacketRegistry.all().values());
        for (PacketRegistry.PacketInfo info : all) {
            if (ToServerPacket.class.isAssignableFrom(info.type())) {
                types.add((Class<? extends Packet>) info.type());
            }
        }
        return types;
    }
}
