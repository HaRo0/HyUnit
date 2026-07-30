package net.haro0.hytale.hyunit.testkit;

import com.hypixel.hytale.protocol.Packet;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Names the to-server packets a method puts on the wire.
 *
 * <p>Methods that model an action take world units, so the packets they send are invisible to
 * reflection. Declaring them makes protocol coverage something a test derives from
 * {@code PacketRegistry} and the compiler, rather than from a hand-kept list that goes stale.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Sends {

    /**
     * The packet types this method sends.
     *
     * @return one or more to-server packet classes
     */
    Class<? extends Packet>[] value();
}
