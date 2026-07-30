package net.haro0.hytale.hyunit.auth;

import com.hypixel.hytale.protocol.packets.connection.Connect;
import com.hypixel.hytale.server.core.Options;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Lets simulated players complete the development login on a server running in
 * {@code authenticated} mode, so they can share a world with a real client.
 *
 * <p>A real client cannot join a server in {@code insecure} mode, and a simulated player cannot
 * perform the authenticated login, which needs a session token scoped {@code hytale:client} that
 * only the official launcher can mint. Those two facts are what normally make the modes mutually
 * exclusive.
 *
 * <p>The methods here are called from {@code InitialPacketHandler} by
 * {@link net.haro0.hytale.hyunit.transformer.AuthModeTransformer}, and answer one question: should
 * <em>this</em> connection be treated as a development connection? Only connections that present
 * {@link #SENTINEL} as their identity token are, so a real client — which sends a genuine token —
 * takes the untouched authenticated path.
 *
 * <p>Connections admitted this way are <strong>not authenticated</strong>: the server accepts the
 * uuid and username they claim. That is the same trust model {@code insecure} mode already uses,
 * and it applies only inside a HyUnit test JVM, to connections carrying the sentinel.
 */
public final class BotConnections {

    /** The identity token a simulated player sends in place of a real one. */
    public static final String SENTINEL = "hyunit:simulated-player";

    private static final Map<Object, Boolean> DEVELOPMENT_CONNECTIONS =
        Collections.synchronizedMap(new WeakHashMap<>());

    private BotConnections() {
    }

    /**
     * Decides the effective auth mode for a connecting client, and remembers the decision so the
     * follow-up {@code InsecurePlayerOptions} is accepted too.
     *
     * @param authMode the mode the server was started with
     * @param handler the per-connection {@code InitialPacketHandler}
     * @param packet the {@code Connect} packet just received
     * @return {@code INSECURE} for a simulated player, otherwise {@code authMode} unchanged
     */
    public static Object onConnect(Object authMode, Object handler, Object packet) {
        if (packet instanceof Connect connect && SENTINEL.equals(connect.identityToken)) {
            DEVELOPMENT_CONNECTIONS.put(handler, Boolean.TRUE);
            return Options.AuthMode.INSECURE;
        }
        return authMode;
    }

    /**
     * Decides the effective auth mode when a connection sends its development player options.
     *
     * @param authMode the mode the server was started with
     * @param handler the per-connection {@code InitialPacketHandler}
     * @return {@code INSECURE} if this connection was admitted as a simulated player
     */
    public static Object onInsecureOptions(Object authMode, Object handler) {
        return DEVELOPMENT_CONNECTIONS.containsKey(handler) ? Options.AuthMode.INSECURE : authMode;
    }
}
