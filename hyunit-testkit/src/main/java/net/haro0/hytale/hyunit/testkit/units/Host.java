package net.haro0.hytale.hyunit.testkit.units;

import java.util.Objects;

/**
 * A host and port a server access level applies to.
 *
 * <p>The wire carries the port as a signed {@code short}. Unlike {@link Rgb}'s range, 0-65535 here
 * is not an inference about Hytale: a port is an unsigned 16-bit value by definition of the
 * transport, so nothing a capture could show would falsify it.
 *
 * @param host the host name
 * @param port the port, 0-65535
 */
public record Host(String host, int port) {

    /**
     * Checks the host is present and the port is in range.
     *
     * @throws NullPointerException if the host is null
     * @throws IllegalArgumentException if the port is outside 0-65535
     */
    public Host {
        Objects.requireNonNull(host, "host");
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("Port is " + port + ", outside 0-65535.");
        }
    }
}
