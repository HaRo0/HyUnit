package net.haro0.hytale.hyunit.testkit;

import com.hypixel.hytale.protocol.Asset;
import com.hypixel.hytale.protocol.HostAddress;
import com.hypixel.hytale.protocol.InstantData;
import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.PlayerSkin;
import com.hypixel.hytale.protocol.packets.auth.AuthToken;
import com.hypixel.hytale.protocol.packets.auth.PasswordResponse;
import com.hypixel.hytale.protocol.packets.connection.ClientDisconnect;
import com.hypixel.hytale.protocol.packets.connection.ClientDisconnectReason;
import com.hypixel.hytale.protocol.packets.connection.ClientType;
import com.hypixel.hytale.protocol.packets.connection.Connect;
import com.hypixel.hytale.protocol.packets.connection.DisconnectType;
import com.hypixel.hytale.protocol.packets.connection.InsecurePlayerOptions;
import com.hypixel.hytale.protocol.packets.connection.Pong;
import com.hypixel.hytale.protocol.packets.connection.PongType;
import com.hypixel.hytale.protocol.packets.player.ClientReady;
import com.hypixel.hytale.protocol.packets.serveraccess.Access;
import com.hypixel.hytale.protocol.packets.serveraccess.SetServerAccess;
import com.hypixel.hytale.protocol.packets.serveraccess.UpdateServerAccess;
import com.hypixel.hytale.protocol.packets.setup.RequestAssets;
import com.hypixel.hytale.protocol.packets.setup.SetupFinalize;
import com.hypixel.hytale.protocol.packets.setup.ViewRadius;
import net.haro0.hytale.hyunit.auth.BotConnections;

/**
 * The typed connection and session sends, reached from {@link TestPlayer#session()}.
 *
 * <p>Everything about the connection itself: the login stages, the keepalive reply, the disconnect
 * notice and the server-access controls.
 *
 * <p>The login stages are individually callable but are <em>not</em> a sequence to reassemble by
 * hand. {@link TestPlayer#join(String)} drives them in order and waits for the server's handler
 * transitions between them; sending ahead of one is rejected as an unexpected packet.
 */
public final class SessionSends {

    /**
     * The server rejects any {@code Connect} whose CRC does not match this. The value is
     * a literal in {@code InitialPacketHandler.handle(Connect)} with no referenceable
     * symbol, so it is pinned to the server build and must be re-read when Hytale updates.
     */
    private static final int PROTOCOL_CRC = 1316766548;

    private final TestPlayer player;

    SessionSends(TestPlayer player) {
        this.player = player;
    }

    /**
     * Opens a connection with this build's protocol CRC, the client version the testkit claims,
     * and the sentinel identity token that marks the connection as simulated so a server running
     * in authenticated mode still accepts the development login.
     *
     * <p>Only meaningful as the first packet on a fresh stream. The login sends this itself; call
     * it directly only when driving the staged handshake by hand, in which case the server's
     * {@code RequestInsecurePlayerOptions} must be awaited before the next step.
     *
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(Connect.class)
    @Uncalibrated(area = "session")
    public TestPlayer sendConnect() throws Exception {
        Connect connect = new Connect();
        connect.protocolCrc = PROTOCOL_CRC;
        connect.protocolBuildNumber = 100;
        connect.clientVersion = "0.5.7";
        connect.clientType = ClientType.Game;
        connect.language = "en_US";
        connect.identityToken = BotConnections.SENTINEL;
        return send(connect);
    }

    /**
     * Claims this player's identity, which is what the insecure login answers
     * {@code RequestInsecurePlayerOptions} with. Sends the uuid, username and skin the player was
     * constructed with, so {@link TestPlayer#skin(PlayerSkin)} has to have run before this.
     *
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(InsecurePlayerOptions.class)
    @Uncalibrated(area = "session")
    public TestPlayer sendPlayerOptions() throws Exception {
        InsecurePlayerOptions options = new InsecurePlayerOptions();
        options.uuid = player.uuid();
        options.username = player.username();
        options.skin = player.skin;
        return send(options);
    }

    /**
     * Asks the server for the assets the client does not already have. The login sends an empty
     * request, since a simulated player renders nothing and needs no asset payload.
     *
     * @param assets the assets wanted, none for an empty request
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(RequestAssets.class)
    @Uncalibrated(area = "session")
    public TestPlayer requestAssets(Asset... assets) throws Exception {
        RequestAssets request = new RequestAssets();
        request.assets = assets;
        return send(request);
    }

    /**
     * Reports how much world around it the client wants streamed. A simulated player logs in with
     * a deliberately small radius, because chunk payloads are the bulk of what a join transfers
     * and nothing asserts on them.
     *
     * @param value the radius the client reports, in whatever unit the server reads it as
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ViewRadius.class)
    @Uncalibrated(area = "session")
    public TestPlayer viewRadius(int value) throws Exception {
        ViewRadius radius = new ViewRadius();
        radius.value = value;
        return send(radius);
    }

    /**
     * Closes the setup stage, after which the server moves the player towards a world. Carries no
     * fields.
     *
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SetupFinalize.class)
    @Uncalibrated(area = "session")
    public TestPlayer setupFinalize() throws Exception {
        return send(new SetupFinalize());
    }

    /**
     * Signals how much of the world the client is ready for. The login sends these itself; this is
     * for tests that drive readiness by hand.
     *
     * @param readyForChunks whether the client will accept chunk data
     * @param readyForGameplay whether the client is ready to be played
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ClientReady.class)
    @Uncalibrated(area = "movement")
    public TestPlayer clientReady(boolean readyForChunks, boolean readyForGameplay)
            throws Exception {
        ClientReady ready = new ClientReady();
        ready.readyForChunks = readyForChunks;
        ready.readyForGameplay = readyForGameplay;
        return send(ready);
    }

    /**
     * Answers an authenticated server's challenge.
     *
     * <p>Unused by the simulated login, which identifies itself with a sentinel token instead.
     * Both fields are credential-shaped and are masked out of packet dumps.
     *
     * @param accessToken the account's access token
     * @param serverAuthorizationGrant the grant naming the server being joined
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(AuthToken.class)
    @Uncalibrated(area = "session")
    public TestPlayer authToken(String accessToken, String serverAuthorizationGrant)
            throws Exception {
        AuthToken token = new AuthToken();
        token.accessToken = accessToken;
        token.serverAuthorizationGrant = serverAuthorizationGrant;
        return send(token);
    }

    /**
     * Answers a password-protected server's prompt with an already-hashed password. The wire
     * carries the hash rather than the password, and nothing observed says which algorithm
     * produces it.
     *
     * @param hash the hashed password
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(PasswordResponse.class)
    @Uncalibrated(area = "session")
    public TestPlayer passwordResponse(byte[] hash) throws Exception {
        PasswordResponse response = new PasswordResponse();
        response.hash = hash;
        return send(response);
    }

    /**
     * Answers the server's keepalive. {@link TestPlayer} replies to pings on its own, so this is
     * only needed by a test that drives the keepalive by hand.
     *
     * @param id the ping's id, echoed back
     * @param time the ping's timestamp, echoed back
     * @param type what prompted the reply
     * @param packetQueueSize how many packets the client reports still queued
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(Pong.class)
    @Uncalibrated(area = "session")
    public TestPlayer pong(int id, InstantData time, PongType type, int packetQueueSize)
            throws Exception {
        Pong pong = new Pong();
        pong.id = id;
        pong.time = time;
        pong.type = type;
        pong.packetQueueSize = (short) packetQueueSize;
        return send(pong);
    }

    /**
     * Tells the server the client is leaving, and why.
     *
     * <p>Sends the packet and nothing else — the QUIC connection stays open until
     * {@link TestPlayer#close()} tears it down, so a test can assert on what the server does with
     * the notice.
     *
     * @param reason why the client is going
     * @param type how it is going
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ClientDisconnect.class)
    @Uncalibrated(area = "session")
    public TestPlayer sendDisconnect(ClientDisconnectReason reason, DisconnectType type)
            throws Exception {
        ClientDisconnect disconnect = new ClientDisconnect();
        disconnect.reason = reason;
        disconnect.type = type;
        return send(disconnect);
    }

    /**
     * Sets who may join the server, optionally behind a password.
     *
     * @param access the access level to apply
     * @param password the password to require, or null for none
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SetServerAccess.class)
    @Uncalibrated(area = "session")
    public TestPlayer setServerAccess(Access access, String password) throws Exception {
        SetServerAccess set = new SetServerAccess();
        set.access = access;
        set.password = password;
        return send(set);
    }

    /**
     * Revises the server's access level and the hosts it names.
     *
     * @param access the access level to apply
     * @param hosts the hosts the level applies to
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(UpdateServerAccess.class)
    @Uncalibrated(area = "session")
    public TestPlayer updateServerAccess(Access access, HostAddress... hosts) throws Exception {
        UpdateServerAccess update = new UpdateServerAccess();
        update.access = access;
        update.hosts = hosts;
        return send(update);
    }

    private TestPlayer send(Packet packet) throws Exception {
        player.send(packet);
        return player;
    }
}
