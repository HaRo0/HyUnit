package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.PacketRegistry;
import com.hypixel.hytale.protocol.ToServerPacket;
import net.haro0.hytale.hyunit.testkit.Sends;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Derives protocol coverage from {@code PacketRegistry} rather than a hand-kept list, so a Hytale
 * update that changes the packet set fails here and nowhere else.
 *
 * <p>The surface is complete, so coverage is asserted as an equality rather than as a rising
 * floor: a Hytale update that adds a to-server packet fails here until a typed send for it exists.
 */
class ToServerCoverageTest {

    /**
     * How many packets the server accepts on this build. Not a target — a fact the registry is
     * asserted against, so a Hytale update is reported as a change to the protocol rather than as
     * a mysterious coverage shift.
     */
    private static final int TO_SERVER_PACKETS = 139;


    @Test
    void theServerAcceptsExactlyTheKnownPacketSet() {
        assertEquals(TO_SERVER_PACKETS, toServerPackets().size(),
            "The set of packets the server accepts has changed. Re-read the protocol, then update"
                + " TO_SERVER_PACKETS and the sends that reference the affected packets.");
    }

    @Test
    void everyPacketTheServerAcceptsIsReachableThroughATypedSend() {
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

        Set<String> missing = new TreeSet<>();
        for (Class<? extends Packet> packet : known) {
            if (!covered.contains(packet.getName())) {
                missing.add(packet.getName());
            }
        }

        assertTrue(missing.isEmpty(),
            "The surface is complete, so every packet the server accepts must stay reachable"
                + " through a typed send. These are not: " + missing);
        assertEquals(TO_SERVER_PACKETS, covered.size(),
            "Typed sends cover " + covered.size() + " packets but the server accepts "
                + TO_SERVER_PACKETS + ". Covered: " + covered);
    }

    @SuppressWarnings("unchecked")
    private static Set<Class<? extends Packet>> toServerPackets() {
        Set<Class<? extends Packet>> types = new LinkedHashSet<>();
        List<PacketRegistry.PacketInfo> all = List.copyOf(PacketRegistry.all().values());
        for (PacketRegistry.PacketInfo info : all) {
            if (ToServerPacket.class.isAssignableFrom(info.type())) {
                types.add((Class<? extends Packet>) info.type());
            }
        }
        return types;
    }
}
