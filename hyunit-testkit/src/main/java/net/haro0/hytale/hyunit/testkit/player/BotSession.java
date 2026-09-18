package net.haro0.hytale.hyunit.testkit.player;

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
import com.hypixel.hytale.protocol.packets.serveraccess.ConfigureIcePeer;
import com.hypixel.hytale.protocol.packets.serveraccess.SetServerAccess;
import com.hypixel.hytale.protocol.packets.serveraccess.UpdateServerAccess;
import com.hypixel.hytale.protocol.packets.setup.RequestAssets;
import com.hypixel.hytale.protocol.packets.setup.SetupFinalize;
import com.hypixel.hytale.protocol.packets.setup.ViewRadius;
import net.haro0.hytale.hyunit.testkit.Sends;
import net.haro0.hytale.hyunit.testkit.Uncalibrated;
import net.haro0.hytale.hyunit.testkit.units.AssetRef;
import net.haro0.hytale.hyunit.testkit.units.DisconnectKind;
import net.haro0.hytale.hyunit.testkit.units.Host;
import net.haro0.hytale.hyunit.testkit.units.LeaveReason;
import net.haro0.hytale.hyunit.testkit.units.PongKind;
import net.haro0.hytale.hyunit.testkit.units.Skin;
import net.haro0.hytale.hyunit.testkit.units.Visibility;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The typed connection and session sends, reached from {@link TestPlayer#session()}.
 *
 * <p>Everything about the connection itself: the login stages, the keepalive reply, the disconnect
 * notice and the server-access controls.
 *
 * <p>The player's cosmetics live here too. There is no to-server appearance packet at all: a skin
 * reaches the wire once, as a field of {@link InsecurePlayerOptions}, which is a login stage on
 * this facade. Grouping it anywhere else would separate the value from its only reader.
 *
 * <p>The login stages are individually callable but are <em>not</em> a sequence to reassemble by
 * hand. {@link TestPlayer#join(String)} drives them in order and waits for the server's handler
 * transitions between them; sending ahead of one is rejected as an unexpected packet.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class BotSession {

    /**
     * The server rejects any {@code Connect} whose CRC does not match this. It is
     * {@code ProtocolSettings.PROTOCOL_CRC} in the server jar — a compile-time constant, so naming
     * the symbol would inline this same literal rather than track anything. Pinned to the server
     * build and re-read from the installed jar when Hytale updates.
     */
    private static final int PROTOCOL_CRC = -423274174;

    /**
     * What a simulated player claims in place of the {@code hytale:client} session token a real
     * client presents, which only the official launcher can mint. The development login the server
     * runs in {@code insecure} mode does not check it.
     */
    private static final String IDENTITY_TOKEN = "hyunit:simulated-player";

    private final TestPlayer player;

    /**
     * The cosmetics the game has cached for a player, if it has ever seen them. The client writes
     * these per uuid, so a simulated player that borrows a real player's uuid looks like them
     * rather than like a default.
     *
     * @param uuid the player to look up
     * @return the cached cosmetics, or empty when nothing is cached or the cache is unreadable
     */
    public static Optional<Skin> cachedSkin(UUID uuid) {
        String configured = System.getProperty("hyunit.skinCache");
        String directory = configured;
        if (directory == null || directory.isBlank()) {
            String appData = System.getenv("APPDATA");
            if (appData == null || appData.isBlank()) {
                return Optional.empty();
            }
            directory = appData + "/Hytale/UserData/CachedPlayerSkins";
        }

        Path file = Path.of(directory, uuid + ".json");
        if (!Files.isReadable(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(fromProtocol(parseSkin(Files.readString(file))));
        } catch (Exception e) {
            // A cache we cannot read is not worth failing a test over; the default still renders.
            return Optional.empty();
        }
    }

    /**
     * A complete, valid set of cosmetics, used when nothing is cached for the player's uuid. A
     * player with no skin joins with nothing rendered, which makes a bot effectively invisible
     * when you are looking at one from a real client.
     *
     * <p>Every slot is validated on login against {@code Cosmetics/CharacterCreator/*.json} in
     * {@code Assets.zip}, and a wrong value is not reported as a bad skin: a part that carries a
     * gradient set and no textures reaches a null map inside {@code CosmeticsModule} and the login
     * fails with {@code internalServerError}. A slot naming such a part — the overpants below — has
     * to use a colour from its gradient set rather than a texture name.
     *
     * @return the skin HyUnit sends at login; immutable, so use {@code toBuilder()} to vary a slot
     */
    public static Skin defaultSkin() {
        PlayerSkin skin = new PlayerSkin();
        skin.bodyCharacteristic = "Muscular.10";
        skin.underwear = "Suit.Green";
        skin.face = "Face_MakeUp_HeavyEyeliner";
        skin.ears = "Elf_Ears_Large";
        skin.mouth = "Mouth_Cute";
        skin.haircut = "Witch.Black";
        skin.eyebrows = "Serious.Black";
        skin.eyes = "Square_Eyes.GreenLight";
        skin.pants = "Shorty_Rotten.Brown";
        skin.overpants = "LongSocks_Plain.White";
        skin.undertop = "FarmerTop.Orange";
        skin.overtop = "Pookah_Necklace.White";
        skin.shoes = "SlipOns.Turquoise";
        return fromProtocol(skin);
    }

    /**
     * The wire form of a skin, or null when there is none to send. Twenty assignments each way,
     * because every slot is nullable on the wire and a dropped one is invisible: the player simply
     * renders without it and the login still succeeds.
     */
    static PlayerSkin toProtocol(Skin skin) {
        if (skin == null) {
            return null;
        }
        PlayerSkin wire = new PlayerSkin();
        wire.bodyCharacteristic = skin.bodyCharacteristic();
        wire.underwear = skin.underwear();
        wire.face = skin.face();
        wire.eyes = skin.eyes();
        wire.ears = skin.ears();
        wire.mouth = skin.mouth();
        wire.facialHair = skin.facialHair();
        wire.haircut = skin.haircut();
        wire.eyebrows = skin.eyebrows();
        wire.pants = skin.pants();
        wire.overpants = skin.overpants();
        wire.undertop = skin.undertop();
        wire.overtop = skin.overtop();
        wire.shoes = skin.shoes();
        wire.headAccessory = skin.headAccessory();
        wire.faceAccessory = skin.faceAccessory();
        wire.earAccessory = skin.earAccessory();
        wire.skinFeature = skin.skinFeature();
        wire.gloves = skin.gloves();
        wire.cape = skin.cape();
        return wire;
    }

    /** The skin a wire form describes, or null when there is none. */
    static Skin fromProtocol(PlayerSkin wire) {
        if (wire == null) {
            return null;
        }
        return Skin.builder()
            .bodyCharacteristic(wire.bodyCharacteristic)
            .underwear(wire.underwear)
            .face(wire.face)
            .eyes(wire.eyes)
            .ears(wire.ears)
            .mouth(wire.mouth)
            .facialHair(wire.facialHair)
            .haircut(wire.haircut)
            .eyebrows(wire.eyebrows)
            .pants(wire.pants)
            .overpants(wire.overpants)
            .undertop(wire.undertop)
            .overtop(wire.overtop)
            .shoes(wire.shoes)
            .headAccessory(wire.headAccessory)
            .faceAccessory(wire.faceAccessory)
            .earAccessory(wire.earAccessory)
            .skinFeature(wire.skinFeature)
            .gloves(wire.gloves)
            .cape(wire.cape)
            .build();
    }

    /**
     * The wire form of an instant, or null for one that was never set. The mapping is the engine's
     * own, in {@code WorldTimeResource.instantToInstantData}.
     */
    static InstantData toProtocol(Instant time) {
        return time == null ? null : new InstantData(time.getEpochSecond(), time.getNano());
    }

    /**
     * The instant a wire timestamp stands for, or null when the field was not set. Null is carried
     * through rather than defaulted: a ping arrives with a nullable timestamp, and inventing one
     * would put a value on the wire that no recording shows.
     */
    static Instant fromProtocol(InstantData time) {
        return time == null ? null : Instant.ofEpochSecond(time.seconds, time.nanos);
    }

    /**
     * Opens a connection with this build's protocol CRC, the client version the testkit claims,
     * and the identity token a simulated player presents in place of a real session token.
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
        connect.identityToken = IDENTITY_TOKEN;
        return send(connect);
    }

    /**
     * Replaces the cosmetics this player will join with. Must be called before
     * {@link #sendPlayerOptions}, which is the only thing that puts a skin on the wire, so it is
     * only useful on a connection being driven by hand rather than by the {@code join} helpers.
     *
     * @param skin the cosmetics to send
     * @return this player
     */
    public TestPlayer skin(Skin skin) {
        player.skin = skin;
        return player;
    }

    /**
     * Claims this player's identity, which is what the insecure login answers
     * {@code RequestInsecurePlayerOptions} with. Sends the uuid, username and skin the player was
     * constructed with, so {@link #skin(Skin)} has to have run before this.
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
        options.skin = toProtocol(player.skin);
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
    public TestPlayer requestAssets(AssetRef... assets) throws Exception {
        RequestAssets request = new RequestAssets();
        request.assets = new Asset[assets.length];
        for (int i = 0; i < assets.length; i++) {
            Asset asset = new Asset();
            asset.hash = assets[i].hash();
            asset.name = assets[i].name();
            request.assets[i] = asset;
        }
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
     * @param time the ping's timestamp, echoed back; null echoes a ping that carried none, which is
     *     what the field's nullability on the wire means
     * @param type what prompted the reply
     * @param packetQueueSize how many packets the client reports still queued
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(Pong.class)
    @Uncalibrated(area = "session")
    public TestPlayer pong(int id, Instant time, PongKind type, int packetQueueSize)
            throws Exception {
        Pong pong = new Pong();
        pong.id = id;
        pong.time = toProtocol(time);
        pong.type = PongType.fromValue(type.wireValue());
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
    public TestPlayer sendDisconnect(LeaveReason reason, DisconnectKind type)
            throws Exception {
        ClientDisconnect disconnect = new ClientDisconnect();
        disconnect.reason = ClientDisconnectReason.fromValue(reason.wireValue());
        disconnect.type = DisconnectType.fromValue(type.wireValue());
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
    public TestPlayer setServerAccess(Visibility access, String password) throws Exception {
        SetServerAccess set = new SetServerAccess();
        set.access = Access.fromValue(access.wireValue());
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
    public TestPlayer updateServerAccess(Visibility access, Host... hosts) throws Exception {
        UpdateServerAccess update = new UpdateServerAccess();
        update.access = Access.fromValue(access.wireValue());
        update.hosts = new HostAddress[hosts.length];
        for (int i = 0; i < hosts.length; i++) {
            HostAddress address = new HostAddress();
            address.host = hosts[i].host();
            address.port = (short) hosts[i].port();
            update.hosts[i] = address;
        }
        return send(update);
    }

    /**
     * Configures, or tears down, the ICE peering the server uses to reach this client directly.
     *
     * <p><strong>A HyUnit server always refuses this and drops the connection.</strong>
     * {@code GamePacketHandler} throws unless the server was started with {@code --singleplayer},
     * which {@code TestServer} never passes, so the refusal does not depend on what is sent here.
     * The send exists because every packet the server accepts is reachable; it is not usable in a
     * test, and no test provokes it: the refusal is an unhandled server-side exception, and raising
     * it on the one shared server takes unrelated tests down too.
     *
     * @param sessionId the peering session this configures
     * @param localUfrag the local ICE username fragment
     * @param localPassword the local ICE password
     * @param remoteUfrag the remote ICE username fragment
     * @param remotePassword the remote ICE password
     * @param remove true to drop the peering rather than establish it
     * @param remoteCandidates the addresses the remote peer offered
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ConfigureIcePeer.class)
    @Uncalibrated(area = "session")
    public TestPlayer configureIcePeer(String sessionId, String localUfrag, String localPassword,
                                       String remoteUfrag, String remotePassword, boolean remove,
                                       Host... remoteCandidates) throws Exception {
        ConfigureIcePeer configure = new ConfigureIcePeer();
        configure.sessionId = sessionId;
        configure.localUfrag = localUfrag;
        configure.localPassword = localPassword;
        configure.remoteUfrag = remoteUfrag;
        configure.remotePassword = remotePassword;
        configure.remove = remove;
        configure.remoteCandidates = new HostAddress[remoteCandidates.length];
        for (int i = 0; i < remoteCandidates.length; i++) {
            HostAddress address = new HostAddress();
            address.host = remoteCandidates[i].host();
            address.port = (short) remoteCandidates[i].port();
            configure.remoteCandidates[i] = address;
        }
        return send(configure);
    }
    private TestPlayer send(Packet packet) throws Exception {
        player.send(packet);
        return player;
    }

    /** Reads the flat {@code "field": "value"} form the client writes, ignoring nulls. */
    private static PlayerSkin parseSkin(String json) {
        PlayerSkin skin = new PlayerSkin();
        Matcher matcher = Pattern.compile("\"(\\w+)\"\\s*:\\s*(?:\"([^\"]*)\"|null)").matcher(json);
        while (matcher.find()) {
            String value = matcher.group(2);
            if (value == null) {
                continue;
            }
            try {
                PlayerSkin.class.getField(matcher.group(1)).set(skin, value);
            } catch (NoSuchFieldException | IllegalAccessException ignored) {
                // A field this build does not have; the rest of the skin is still usable.
            }
        }
        return skin;
    }
}
