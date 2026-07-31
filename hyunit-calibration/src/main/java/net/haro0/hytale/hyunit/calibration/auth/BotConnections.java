package net.haro0.hytale.hyunit.calibration.auth;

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
 * perform the authenticated login, which needs a {@code hytale:client} session token only the
 * official launcher can mint. These methods, called from {@code InitialPacketHandler} by
 * {@link AuthModeTransformer}, decide per connection: only those presenting {@link #SENTINEL} as
 * their identity token take the development path.
 *
 * <p>Connections admitted this way are <strong>not authenticated</strong> — the server accepts the
 * uuid and username they claim, as {@code insecure} mode already does.
 *
 * <p>This lives in {@code hyunit-calibration}, which is not published, and that is the point. A
 * released HyUnit installs only the {@code World} transform, so a server it boots stays
 * {@code insecure} and a retail client cannot join one — which is what the published README says.
 * The capability exists for recording a real client and for driving a test from in-game, both of
 * which need this repo. The literal below is duplicated as a private constant in
 * {@code BotSession.sendConnect()}: published code has to put the token on the wire, but it must
 * not name anything that explains what the token is for.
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
