package net.haro0.hytale.hyunit.testkit;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.PacketRegistry;
import com.hypixel.hytale.protocol.io.PacketIO;
import com.hypixel.hytale.protocol.io.PacketStatsRecorder;
import com.hypixel.hytale.protocol.packets.connection.ClientType;
import com.hypixel.hytale.protocol.packets.connection.Connect;
import com.hypixel.hytale.protocol.packets.connection.InsecurePlayerOptions;
import com.hypixel.hytale.protocol.packets.auth.ConnectAccept;
import com.hypixel.hytale.protocol.packets.connection.Ping;
import com.hypixel.hytale.protocol.packets.connection.RequestInsecurePlayerOptions;
import com.hypixel.hytale.protocol.packets.connection.Pong;
import com.hypixel.hytale.protocol.packets.connection.PongType;
import com.hypixel.hytale.protocol.packets.interface_.ChatMessage;
import com.hypixel.hytale.protocol.packets.player.ClientReady;
import com.hypixel.hytale.protocol.packets.player.JoinWorld;
import com.hypixel.hytale.protocol.Asset;
import com.hypixel.hytale.protocol.BlockPosition;
import com.hypixel.hytale.protocol.BlockRotation;
import com.hypixel.hytale.protocol.InventoryActionType;
import com.hypixel.hytale.protocol.ItemQuantity;
import com.hypixel.hytale.protocol.MouseButtonEvent;
import com.hypixel.hytale.protocol.MouseButtonState;
import com.hypixel.hytale.protocol.MouseButtonType;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.protocol.PlayerSkin;
import com.hypixel.hytale.protocol.Rotation;
import com.hypixel.hytale.protocol.SmartMoveType;
import com.hypixel.hytale.protocol.WorldInteraction;
import com.hypixel.hytale.protocol.packets.entities.MountMovement;
import com.hypixel.hytale.protocol.packets.entities.PlayEmote;
import com.hypixel.hytale.protocol.packets.interaction.DismountNPC;
import com.hypixel.hytale.protocol.packets.interaction.SyncInteractionChain;
import com.hypixel.hytale.protocol.packets.interaction.SyncInteractionChains;
import com.hypixel.hytale.protocol.packets.interface_.ArgValuesRequest;
import com.hypixel.hytale.protocol.packets.interface_.CommandSuggestionsRequest;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageEvent;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageEventType;
import com.hypixel.hytale.protocol.packets.interface_.ExecuteServersidePageCommand;
import com.hypixel.hytale.protocol.packets.interface_.UIDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UpdateLanguage;
import com.hypixel.hytale.protocol.packets.inventory.DropCreativeItem;
import com.hypixel.hytale.protocol.packets.inventory.DropItemStack;
import com.hypixel.hytale.protocol.packets.inventory.InventoryAction;
import com.hypixel.hytale.protocol.packets.inventory.MoveItemStack;
import com.hypixel.hytale.protocol.packets.inventory.SetActiveSlot;
import com.hypixel.hytale.protocol.packets.inventory.SetCreativeItem;
import com.hypixel.hytale.protocol.packets.inventory.SmartGiveCreativeItem;
import com.hypixel.hytale.protocol.packets.inventory.SmartMoveItemStack;
import com.hypixel.hytale.protocol.packets.inventory.SwitchHotbarBlockSet;
import com.hypixel.hytale.protocol.packets.player.ClientMovement;
import com.hypixel.hytale.protocol.packets.player.ClientPlaceBlock;
import com.hypixel.hytale.protocol.packets.player.LoadHotbar;
import com.hypixel.hytale.protocol.packets.player.MouseInteraction;
import com.hypixel.hytale.protocol.packets.player.RemoveMapMarker;
import com.hypixel.hytale.protocol.packets.player.SaveHotbar;
import com.hypixel.hytale.protocol.packets.player.SelectionToolShowTriggerVolumes;
import com.hypixel.hytale.protocol.packets.player.SyncPlayerPreferences;
import com.hypixel.hytale.protocol.packets.window.ClientOpenWindow;
import com.hypixel.hytale.protocol.packets.window.CloseWindow;
import com.hypixel.hytale.protocol.packets.window.SelectSlotAction;
import com.hypixel.hytale.protocol.packets.window.SendWindowAction;
import com.hypixel.hytale.protocol.packets.window.WindowAction;
import com.hypixel.hytale.protocol.packets.window.WindowType;
import com.hypixel.hytale.protocol.packets.world.SetPaused;
import com.hypixel.hytale.protocol.packets.setup.RequestAssets;
import com.hypixel.hytale.protocol.packets.setup.SetupFinalize;
import com.hypixel.hytale.protocol.packets.setup.ViewRadius;
import com.hypixel.hytale.protocol.Color;
import com.hypixel.hytale.protocol.HostAddress;
import com.hypixel.hytale.protocol.InstantData;
import com.hypixel.hytale.protocol.packets.auth.AuthToken;
import com.hypixel.hytale.protocol.packets.auth.PasswordResponse;
import com.hypixel.hytale.protocol.packets.camera.RequestFlyCameraMode;
import com.hypixel.hytale.protocol.packets.connection.ClientDisconnect;
import com.hypixel.hytale.protocol.packets.connection.ClientDisconnectReason;
import com.hypixel.hytale.protocol.packets.connection.DisconnectType;
import com.hypixel.hytale.protocol.packets.machinima.RequestMachinimaActorModel;
import com.hypixel.hytale.protocol.packets.machinima.SceneUpdateType;
import com.hypixel.hytale.protocol.packets.machinima.UpdateMachinimaScene;
import com.hypixel.hytale.protocol.packets.serveraccess.Access;
import com.hypixel.hytale.protocol.packets.serveraccess.SetServerAccess;
import com.hypixel.hytale.protocol.packets.serveraccess.UpdateServerAccess;
import com.hypixel.hytale.protocol.packets.stream.StreamOpen;
import com.hypixel.hytale.protocol.packets.stream.StreamType;
import com.hypixel.hytale.protocol.packets.voice.VoiceData;
import com.hypixel.hytale.protocol.packets.worldmap.CreateUserMarker;
import com.hypixel.hytale.protocol.packets.worldmap.TeleportToWorldMapMarker;
import com.hypixel.hytale.protocol.packets.worldmap.TeleportToWorldMapPosition;
import com.hypixel.hytale.protocol.packets.worldmap.UpdateWorldMapVisible;
import com.hypixel.hytale.server.core.NameMatching;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;
import net.haro0.hytale.hyunit.auth.BotConnections;
import net.haro0.hytale.hyunit.testkit.internal.MovementSimulator;
import net.haro0.hytale.hyunit.testkit.tools.AssetEditorTool;
import net.haro0.hytale.hyunit.testkit.tools.BuilderTool;
import net.haro0.hytale.hyunit.testkit.tools.TriggerVolumeTool;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.buffer.UnpooledByteBufAllocator;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioDatagramChannel;
import io.netty.handler.codec.quic.Quic;
import io.netty.handler.codec.quic.QuicChannel;
import io.netty.handler.codec.quic.QuicClientCodecBuilder;
import io.netty.handler.codec.quic.QuicSslContext;
import io.netty.handler.codec.quic.QuicSslContextBuilder;
import io.netty.handler.codec.quic.QuicStreamChannel;
import io.netty.handler.codec.quic.QuicStreamType;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import io.netty.handler.ssl.util.SelfSignedCertificate;

import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A simulated player that connects to the in-process test server over QUIC and
 * completes the insecure/development login, so tests can exercise code paths that
 * require a real player — commands, inventories, interactions.
 *
 * <p>Everything needed is on the Hytale server jar: it bundles Netty's QUIC codec,
 * BoringSSL and the platform natives, so there is no extra dependency.
 */
public final class TestPlayer implements AutoCloseable {

    /**
     * The server rejects any {@code Connect} whose CRC does not match this. The value is
     * a literal in {@code InitialPacketHandler.handle(Connect)} with no referenceable
     * symbol, so it is pinned to the server build and must be re-read when Hytale updates.
     */
    private static final int PROTOCOL_CRC = 1316766548;

    private static final int MAX_DECODED_PAYLOAD = 64 * 1024;

    /**
     * The player's hotbar. Inventory section ids are negative; passing an id the player does not
     * have disconnects them with "Invalid inventory section ID".
     */
    public static final int HOTBAR_SECTION = InventoryComponent.HOTBAR_SECTION_ID;

    /** The player's main storage section. */
    public static final int STORAGE_SECTION = InventoryComponent.STORAGE_SECTION_ID;

    /** The player's armour section. */
    public static final int ARMOR_SECTION = InventoryComponent.ARMOR_SECTION_ID;

    /** The player's utility section. */
    public static final int UTILITY_SECTION = InventoryComponent.UTILITY_SECTION_ID;

    private final String username;
    private final UUID uuid;
    private PlayerSkin skin;
    private final NioEventLoopGroup group;
    private final Channel udpChannel;
    private final QuicChannel quicChannel;
    private QuicStreamChannel gameStream;

    private TestPlayer(String username, UUID uuid, NioEventLoopGroup group,
                             Channel udpChannel, QuicChannel quicChannel) {
        this.username = username;
        this.uuid = uuid;
        this.skin = cachedSkin(uuid).orElseGet(TestPlayer::defaultSkin);
        this.group = group;
        this.udpChannel = udpChannel;
        this.quicChannel = quicChannel;
    }

    /**
     * Connects a player and blocks until the server reports it joined a world.
     *
     * @throws AssertionError if the login does not complete within {@code timeoutMillis}
     */
    public static TestPlayer join(String username, long timeoutMillis) throws Exception {
        return join(username, UUID.randomUUID(), timeoutMillis);
    }

    /**
     * Connects a player under a specific uuid and blocks until the server reports it joined a
     * world. Use this when the identity has to be stable across runs — permissions, bans and world
     * data are keyed by uuid, so a random one is a different player every time.
     *
     * @param username the name the player joins under
     * @param uuid the uuid the player claims
     * @param timeoutMillis how long to wait for the join to complete
     * @return the connected player
     * @throws AssertionError if the login does not complete within {@code timeoutMillis}
     */
    public static TestPlayer join(String username, UUID uuid, long timeoutMillis) throws Exception {
        TestPlayer client = connect(username, uuid);
        try {
            client.login();
            client.awaitJoined(timeoutMillis);
            return client;
        } catch (Throwable t) {
            client.close();
            throw t;
        }
    }

    public static TestPlayer join(String username) throws Exception {
        return join(username, 60_000);
    }

    /**
     * Connects a player under a specific uuid, with the default timeout.
     *
     * @param username the name the player joins under
     * @param uuid the uuid the player claims
     * @return the connected player
     */
    public static TestPlayer join(String username, UUID uuid) throws Exception {
        return join(username, uuid, 60_000);
    }

    private static TestPlayer connect(String username, UUID uuid) throws Exception {
        Quic.ensureAvailability();

        SelfSignedCertificate cert = new SelfSignedCertificate("hyunit-" + username);
        QuicSslContext ssl = QuicSslContextBuilder.forClient()
            .keyManager(cert.key(), null, cert.cert())
            .trustManager(InsecureTrustManagerFactory.INSTANCE)
            .applicationProtocols("hytale/2")
            .build();

        // These limits govern what the SERVER may open toward us. Universe.addPlayer sets
        // up auxiliary streams during join, so leaving the unidirectional limits at their
        // default of zero fails the join with STREAM_LIMIT_ERROR.
        ChannelHandler codec = new QuicClientCodecBuilder()
            .sslContext(ssl)
            .maxIdleTimeout(30, TimeUnit.SECONDS)
            .initialMaxData(32 * 1024 * 1024)
            .initialMaxStreamDataBidirectionalLocal(8 * 1024 * 1024)
            .initialMaxStreamDataBidirectionalRemote(8 * 1024 * 1024)
            .initialMaxStreamsBidirectional(64)
            .initialMaxStreamDataUnidirectional(8 * 1024 * 1024)
            .initialMaxStreamsUnidirectional(64)
            .build();

        NioEventLoopGroup group = new NioEventLoopGroup(2);
        Channel udp = new Bootstrap().group(group).channel(NioDatagramChannel.class)
            .handler(codec).bind(new InetSocketAddress("127.0.0.1", 0)).sync().channel();

        QuicChannel quic = QuicChannel.newBootstrap(udp)
            .streamHandler(new ChannelInitializer<Channel>() {
                @Override
                protected void initChannel(Channel ch) {
                    ch.pipeline().addLast(new Discard());
                }
            })
            .remoteAddress(new InetSocketAddress("127.0.0.1", TestServer.port()))
            .connect().get(20, TimeUnit.SECONDS);

        TestPlayer client =
            new TestPlayer(username, uuid, group, udp, quic);
        client.gameStream = quic
            .createStream(QuicStreamType.BIDIRECTIONAL, client.new Recorder())
            .sync().getNow();
        return client;
    }

    /**
     * The cosmetics the game has cached for a player, if it has ever seen them. The client writes
     * these per uuid, so a simulated player that borrows a real player's uuid looks like them
     * rather than like a default.
     *
     * @param uuid the player to look up
     * @return the cached cosmetics, or empty when nothing is cached or the cache is unreadable
     */
    public static Optional<PlayerSkin> cachedSkin(UUID uuid) {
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
            return Optional.of(parseSkin(Files.readString(file)));
        } catch (Exception e) {
            // A cache we cannot read is not worth failing a test over; the default still renders.
            return Optional.empty();
        }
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

    /**
     * A complete, valid set of cosmetics, used when nothing is cached for the player's uuid. A
     * player with no skin joins with nothing rendered, which makes a bot effectively invisible
     * when you are looking at one from a real client.
     *
     * @return a fresh skin, safe to modify
     */
    public static PlayerSkin defaultSkin() {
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
        skin.overpants = "LongSocks_Plain.Default";
        skin.undertop = "FarmerTop.Orange";
        skin.overtop = "Pookah_Necklace.White";
        skin.shoes = "SlipOns.Turquoise";
        return skin;
    }

    /**
     * Replaces the cosmetics this player will join with. Must be called before the login, so it is
     * only useful via {@link #connect}, not the {@code join} helpers.
     *
     * @param skin the cosmetics to send
     */
    public void skin(PlayerSkin skin) {
        this.skin = skin;
    }

    private void login() throws Exception {
        sendConnect();

        // Sending ahead of the server's handler transitions is rejected as an unexpected packet.
        awaitPacket(RequestInsecurePlayerOptions.class, 30_000);

        sendPlayerOptions();

        awaitPacket(ConnectAccept.class, 30_000);

        requestAssets();
        viewRadius(2);
        setupFinalize();

        // ClientReady is unexpected until the server has moved the player into the world, which
        // takes longer when it is reusing an existing player's saved data.
        awaitPacket(JoinWorld.class, 60_000);

        clientReady(true, false);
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
        send(connect);
        return this;
    }

    /**
     * Claims this player's identity, which is what the insecure login answers
     * {@code RequestInsecurePlayerOptions} with. Sends the uuid, username and skin the player was
     * constructed with, so {@link #skin(PlayerSkin)} has to have run before this.
     *
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(InsecurePlayerOptions.class)
    @Uncalibrated(area = "session")
    public TestPlayer sendPlayerOptions() throws Exception {
        InsecurePlayerOptions options = new InsecurePlayerOptions();
        options.uuid = uuid;
        options.username = username;
        options.skin = skin;
        send(options);
        return this;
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
        send(token);
        return this;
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
        send(response);
        return this;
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
        send(request);
        return this;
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
        send(radius);
        return this;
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
        send(new SetupFinalize());
        return this;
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
        send(pong);
        return this;
    }

    /**
     * Tells the server the client is leaving, and why.
     *
     * <p>Sends the packet and nothing else — the QUIC connection stays open until {@link #close()}
     * tears it down, so a test can assert on what the server does with the notice.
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
        send(disconnect);
        return this;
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
        send(set);
        return this;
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
        send(update);
        return this;
    }

    /**
     * Blocks until a packet of {@code type} has been received, or the timeout elapses. Nudges the
     * world for the same reason {@link #awaitJoined} does: the packets the login waits on are
     * produced by world-thread work, so on a world that is not ticking they would never arrive.
     */
    private void awaitPacket(Class<? extends Packet> type, long timeoutMillis)
            throws InterruptedException {
        long deadline = System.nanoTime() + timeoutMillis * 1_000_000L;
        TestWorld testWorld = TestServer.get().world();
        World world = testWorld == null ? null : testWorld.raw();
        WorldTicker ticker = testWorld == null ? null : testWorld.ticker();
        long lastTick = world == null ? 0 : world.getTick();
        long lastProgressNanos = System.nanoTime();

        while (receivedPackets(type).isEmpty()) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("'" + username + "' timed out after " + timeoutMillis
                    + "ms waiting for " + type.getSimpleName() + " during login. received="
                    + inboundPacketNames() + ", serverMessages=" + serverMessages());
            }
            if (world != null && ticker != null) {
                long now = world.getTick();
                if (now != lastTick) {
                    lastTick = now;
                    lastProgressNanos = System.nanoTime();
                } else if (System.nanoTime() - lastProgressNanos > 1_000_000_000L) {
                    ticker.stepTicks(40);
                    lastProgressNanos = System.nanoTime();
                }
            }
            Thread.sleep(5);
        }
    }

    /**
     * Waits for the join to complete, nudging the world when it is not ticking on its own.
     *
     * <p>Joining depends on world-thread progress: {@code World.addPlayer} finishes through
     * {@code thenApplyAsync(..., world)}, and the world executor's queue is only drained by
     * {@code World.tick}. On a world whose base ticking has been stopped the join would
     * otherwise stall until the server's 30-second timeout disconnects the client.
     */
    private void awaitJoined(long timeoutMillis) throws InterruptedException {
        long deadline = System.nanoTime() + timeoutMillis * 1_000_000L;
        TestWorld testWorld = TestServer.get().world();
        World world = testWorld.raw();
        WorldTicker ticker = testWorld.ticker();
        long lastTick = world == null ? 0 : world.getTick();
        long lastProgressNanos = System.nanoTime();

        while (System.nanoTime() < deadline) {
            if (world != null && ticker != null) {
                long now = world.getTick();
                if (now != lastTick) {
                    lastTick = now;
                    lastProgressNanos = System.nanoTime();
                } else if (System.nanoTime() - lastProgressNanos > 1_000_000_000L) {
                    ticker.stepTicks(40);
                    lastProgressNanos = System.nanoTime();
                }
            }
            if (isJoined()) {
                ClientReady inGame = new ClientReady();
                inGame.readyForChunks = true;
                inGame.readyForGameplay = true;
                try {
                    send(inGame);
                    // A real client's first movement packet reports idle. Without one the player
                    // has no movement state, and other clients render it mid-stride.
                    org.joml.Vector3d at = position();
                    if (at != null) {
                        sendMovement(at.x, at.y, at.z, yaw, pitch, MovementSimulator.standing());
                    }
                } catch (Exception e) {
                    throw new IllegalStateException("Failed to signal gameplay readiness", e);
                }
                return;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("Player '" + username + "' did not join within " + timeoutMillis + "ms");
    }

    /**
     * True once the player's entity is live in the world.
     *
     * <p>Deliberately not {@code Universe.getPlayerCount()} — the universe registers the
     * player before the world-thread work that inserts the entity, so the count rises
     * while the entity is still absent.
     */
    public boolean isJoined() {
        PlayerRef ref = playerRef();
        return ref != null && ref.getReference() != null && ref.getReference().isValid();
    }

    public PlayerRef playerRef() {
        Universe universe = Universe.get();
        return universe == null ? null : universe.getPlayerByUsername(username, NameMatching.EXACT);
    }

    /** Sends chat as this player. A message starting with {@code /} runs a command. */
    @Sends(ChatMessage.class)
    @Uncalibrated(area = "chat")
    public void chat(String message) throws Exception {
        send(new ChatMessage(message));
    }

    /**
     * Grants permission nodes to this player. Without this, commands are refused with
     * {@code server.commands.parsing.error.noPermissionForCommand} — a freshly connected
     * player has no permissions at all.
     */
    public TestPlayer grantPermissions(String... nodes) {
        var module = com.hypixel.hytale.server.core.permissions.PermissionsModule.get();
        if (module == null) {
            throw new IllegalStateException("PermissionsModule is not loaded");
        }
        var provider = module.getFirstPermissionProvider();
        if (provider == null) {
            throw new IllegalStateException("no PermissionProvider is registered");
        }
        provider.addUserPermissions(uuid, new java.util.HashSet<>(java.util.Arrays.asList(nodes)));
        return this;
    }

    public String username() {
        return username;
    }

    public UUID uuid() {
        return uuid;
    }

    /**
     * A live component of this player's entity, read on the world thread.
     *
     * @param <T> component type
     * @param type the component type to fetch
     * @return the component, or null if the player has no entity or no such component
     */
    public <T extends com.hypixel.hytale.component.Component<
            com.hypixel.hytale.server.core.universe.world.storage.EntityStore>> T component(
                com.hypixel.hytale.component.ComponentType<
                    com.hypixel.hytale.server.core.universe.world.storage.EntityStore, T> type) {
        return TestServer.get().world().call(() -> {
            PlayerRef ref = playerRef();
            if (ref == null) {
                return null;
            }
            var reference = ref.getReference();
            if (reference == null || !reference.isValid()) {
                return null;
            }
            return reference.getStore().getComponent(reference, type);
        });
    }

    /**
     * This player's current position in the world.
     *
     * @return a copy of the entity's position, or null if it has no entity yet
     */
    public org.joml.Vector3d position() {
        TransformComponent transform = component(TransformComponent.getComponentType());
        return transform == null ? null : new org.joml.Vector3d(transform.getPosition());
    }


    /**
     * Moves to an absolute position, keeping the current orientation.
     *
     * <p>The server validates movement, so a position it considers impossible may be corrected or
     * ignored. Assert on the entity's actual position rather than assuming the move took effect.
     *
     * @param x world x
     * @param y world y
     * @param z world z
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer moveTo(double x, double y, double z) throws Exception {
        return move(x, y, z, yaw, pitch);
    }

    /**
     * Turns to face a direction, keeping the last position sent.
     *
     * @param yawDegrees horizontal rotation
     * @param pitchDegrees vertical rotation
     * @return this player
     * @throws IllegalStateException if no position has been sent yet, since orientation alone
     *     would move the player to the origin
     * @throws Exception if the write fails
     */
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer lookAt(float yawDegrees, float pitchDegrees) throws Exception {
        if (!positionKnown) {
            throw new IllegalStateException("Call moveTo(...) before lookAt(...): a movement packet"
                + " carries an absolute position, so sending orientation alone would move "
                + username + " to the origin.");
        }
        return move(posX, posY, posZ, yawDegrees, pitchDegrees);
    }

    /**
     * Sends a movement packet with both position and orientation.
     *
     * @param x world x
     * @param y world y
     * @param z world z
     * @param yawDegrees horizontal rotation
     * @param pitchDegrees vertical rotation
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer move(double x, double y, double z, float yawDegrees, float pitchDegrees)
            throws Exception {
        return sendMovement(x, y, z, yawDegrees, pitchDegrees, MovementSimulator.standing());
    }

    /**
     * Walks towards a position in small steps, reporting walking movement states and facing the
     * direction of travel.
     *
     * <p>Unlike {@link #moveTo}, which sends one packet with idle states, this sends a series of
     * packets so other clients see continuous motion rather than a jump. Updates are spaced like a
     * real client's, and the number of them is chosen so the player covers the distance at a normal
     * running speed — so the call takes about {@code distance / 5.5} seconds of real time.
     *
     * @param x target x
     * @param y target y
     * @param z target z
     * @return this player
     * @throws Exception if a write fails
     */
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer walkTo(double x, double y, double z) throws Exception {
        org.joml.Vector3d from = positionKnown
            ? new org.joml.Vector3d(posX, posY, posZ) : position();
        double distance = from == null ? 0.0 : from.distance(x, y, z);
        return walkTo(x, y, z, MovementSimulator.stepsFor(distance));
    }

    /**
     * Walks to a position over an explicit number of updates. Prefer
     * {@link #walkTo(double, double, double)}, which paces itself at the speed a real client runs.
     *
     * @param x target x
     * @param y target y
     * @param z target z
     * @param steps how many packets to spread the movement over, at least 1
     * @return this player
     * @throws Exception if a write fails
     */
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer walkTo(double x, double y, double z, int steps) throws Exception {
        return travelTo(x, y, z, steps, MovementSimulator.running());
    }

    /**
     * Spreads a move over {@code steps} updates in the given movement state, facing the direction
     * of travel and settling to standing at the destination.
     */
    private TestPlayer travelTo(double x, double y, double z, int steps, MovementStates states)
            throws Exception {
        requirePosition("walk");
        int count = Math.max(1, steps);
        double startX = posX;
        double startY = posY;
        double startZ = posZ;
        float heading = MovementSimulator.headingDegrees(x - startX, z - startZ);

        for (int i = 1; i <= count; i++) {
            double fraction = (double) i / count;
            sendMovement(startX + (x - startX) * fraction,
                startY + (y - startY) * fraction,
                startZ + (z - startZ) * fraction,
                heading, 0f, states);
            Thread.sleep(Math.max(1L, Math.round(MovementSimulator.STEP_SECONDS * 1000)));
        }
        return sendMovement(x, y, z, heading, 0f, MovementSimulator.standing());
    }

    /**
     * Adopts the entity's position as the last one sent, so a relative action has something to work
     * from. Throws when the player has no entity yet.
     */
    private void requirePosition(String action) {
        if (positionKnown) {
            return;
        }
        org.joml.Vector3d current = position();
        if (current == null) {
            throw new IllegalStateException("Cannot " + action + " before " + username
                + " has a position");
        }
        posX = current.x;
        posY = current.y;
        posZ = current.z;
        positionKnown = true;
    }

    /** Travels {@code blocks} along {@code heading} at the given pace, in that movement state. */
    private TestPlayer travel(float heading, double blocks, double blocksPerSecond,
                              MovementStates states) throws Exception {
        requirePosition("move");
        double[] offset = MovementSimulator.forwardOffset(heading, blocks);
        return travelTo(posX + offset[0], posY, posZ + offset[1],
            MovementSimulator.stepsFor(Math.abs(blocks), blocksPerSecond), states);
    }

    /**
     * Runs forward, in the direction the player is currently facing.
     *
     * @param blocks how far to travel, negative to back up
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer moveForward(double blocks) throws Exception {
        return travel(yaw, blocks, MovementSimulator.RUN_SPEED, MovementSimulator.running());
    }

    /**
     * Runs backwards without turning round, so the player keeps facing the way it was.
     *
     * <p>Note that the packets still report the heading being faced rather than the direction of
     * travel, which is the one thing here that could not be checked against a client.
     *
     * @param blocks how far to travel
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer moveBackward(double blocks) throws Exception {
        return travel(yaw, -blocks, MovementSimulator.RUN_SPEED, MovementSimulator.running());
    }

    /**
     * Steps sideways, a quarter turn from the heading being faced.
     *
     * <p>Which side of the player positive {@code blocks} corresponds to on screen has never been
     * checked against a client; only that it is consistently the opposite of a negative value.
     *
     * @param blocks how far to travel, negative for the other side
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer strafe(double blocks) throws Exception {
        requirePosition("strafe");
        double[] offset = MovementSimulator.strafeOffset(yaw, blocks);
        return travelTo(posX + offset[0], posY, posZ + offset[1],
            MovementSimulator.stepsFor(Math.abs(blocks)), MovementSimulator.running());
    }

    /**
     * Crouches and creeps forward.
     *
     * @param blocks how far to travel
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer sneak(double blocks) throws Exception {
        return travel(yaw, blocks, MovementSimulator.SNEAK_SPEED, MovementSimulator.crouching());
    }

    /**
     * Sprints forward, which is the same path as {@link #moveForward} covered faster and reported
     * in a different movement state.
     *
     * @param blocks how far to travel
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer sprint(double blocks) throws Exception {
        return travel(yaw, blocks, MovementSimulator.SPRINT_SPEED, MovementSimulator.sprinting());
    }

    /**
     * Reports standing still where the player already is, which is what a client sends when input
     * stops. Movement helpers already finish with one of these, so this is only needed after
     * driving the wire directly.
     *
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if the write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer stop() throws Exception {
        requirePosition("stop");
        return sendMovement(posX, posY, posZ, yaw, pitch, MovementSimulator.standing());
    }

    /**
     * Jumps on the spot, sending the whole arc as a series of updates.
     *
     * <p><strong>The arc is invented.</strong> Every other movement fact in this class was read off
     * a recording of a real client; this one was not, because no capture of a client jumping exists
     * yet. The height, the fall speed and the point at which the reported state changes from
     * jumping to falling to standing are plain projectile motion under constants chosen to look
     * reasonable. The server accepts it, which is not evidence of anything. A test that asserts the
     * shape of this arc is a regression lock on invented behaviour — it proves the simulation has
     * not changed, not that it was ever right. Only a {@code movement} capture can retire that
     * distinction.
     *
     * @return this player
     * @throws IllegalStateException if the player has no position yet
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(ClientMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer jump() throws Exception {
        requirePosition("jump");
        double groundY = posY;
        for (MovementSimulator.JumpStep step : MovementSimulator.jumpArc()) {
            sendMovement(posX, groundY + step.heightAboveGround(), posZ, yaw, pitch, step.states());
            Thread.sleep(Math.max(1L, Math.round(MovementSimulator.STEP_SECONDS * 1000)));
        }
        return this;
    }

    private TestPlayer sendMovement(double x, double y, double z, float yawDegrees,
                                    float pitchDegrees, MovementStates states) throws Exception {
        double fromX = positionKnown ? posX : x;
        double fromY = positionKnown ? posY : y;
        double fromZ = positionKnown ? posZ : z;
        send(MovementSimulator.update(fromX, fromY, fromZ, x, y, z, yawDegrees, pitchDegrees,
            states));

        posX = x;
        posY = y;
        posZ = z;
        yaw = yawDegrees;
        pitch = pitchDegrees;
        positionKnown = true;
        return this;
    }


    /**
     * Clicks a block, which is how breaking and using are expressed on the wire.
     *
     * @param x block x
     * @param y block y
     * @param z block z
     * @param button which mouse button
     * @param state pressed or released
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer clickBlock(int x, int y, int z, MouseButtonType button, MouseButtonState state)
            throws Exception {
        MouseInteraction interaction = new MouseInteraction();
        interaction.clientTimestamp = System.currentTimeMillis();
        interaction.activeSlot = activeSlot;

        MouseButtonEvent event = new MouseButtonEvent();
        event.mouseButtonType = button;
        event.state = state;
        event.clicks = 1;
        interaction.mouseButton = event;

        WorldInteraction target = new WorldInteraction();
        target.blockPosition = new BlockPosition(x, y, z);
        target.blockRotation = new BlockRotation(Rotation.None, Rotation.None, Rotation.None);
        interaction.worldInteraction = target;

        send(interaction);
        return this;
    }

    /**
     * Presses and releases the left button on a block, the client's break gesture.
     *
     * @param x block x
     * @param y block y
     * @param z block z
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer breakBlock(int x, int y, int z) throws Exception {
        clickBlock(x, y, z, MouseButtonType.Left, MouseButtonState.Pressed);
        return clickBlock(x, y, z, MouseButtonType.Left, MouseButtonState.Released);
    }

    /**
     * Right-clicks a block, the client's use gesture.
     *
     * @param x block x
     * @param y block y
     * @param z block z
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer useBlock(int x, int y, int z) throws Exception {
        clickBlock(x, y, z, MouseButtonType.Right, MouseButtonState.Pressed);
        return clickBlock(x, y, z, MouseButtonType.Right, MouseButtonState.Released);
    }

    /**
     * Places a block, identified by its numeric block type id.
     *
     * <p>The wire format carries an id rather than a name. Resolve one with
     * {@code world.raw()} and the server's block registry, or place blocks directly with
     * {@link TestWorld#setBlock} when the goal is world state rather than client behaviour.
     *
     * @param x block x
     * @param y block y
     * @param z block z
     * @param blockTypeId numeric block type id
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ClientPlaceBlock.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer placeBlock(int x, int y, int z, int blockTypeId) throws Exception {
        ClientPlaceBlock place = new ClientPlaceBlock();
        place.position = new BlockPosition(x, y, z);
        place.rotation = new BlockRotation(Rotation.None, Rotation.None, Rotation.None);
        place.placedBlockId = blockTypeId;
        send(place);
        return this;
    }


    /**
     * Clicks with nothing under the crosshair, leaving the server to decide what — if anything —
     * the gesture landed on.
     *
     * @param button which mouse button
     * @param state pressed or released
     * @param itemInHandId the item the client believes is held, or null to leave it unset
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer click(MouseButtonType button, MouseButtonState state, String itemInHandId)
            throws Exception {
        MouseInteraction interaction = new MouseInteraction();
        interaction.clientTimestamp = System.currentTimeMillis();
        interaction.activeSlot = activeSlot;
        interaction.itemInHandId = itemInHandId;

        MouseButtonEvent event = new MouseButtonEvent();
        event.mouseButtonType = button;
        event.state = state;
        event.clicks = 1;
        interaction.mouseButton = event;

        send(interaction);
        return this;
    }

    /**
     * Swings at whatever is in front of the player: press and release of the left button with no
     * block named.
     *
     * @return this player
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer attack() throws Exception {
        click(MouseButtonType.Left, MouseButtonState.Pressed, null);
        return click(MouseButtonType.Left, MouseButtonState.Released, null);
    }

    /**
     * Right-clicks with nothing named, the gesture for using whatever the player is pointing at.
     * Use {@link #useBlock} instead when the target block is known.
     *
     * @return this player
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer interact() throws Exception {
        click(MouseButtonType.Right, MouseButtonState.Pressed, null);
        return click(MouseButtonType.Right, MouseButtonState.Released, null);
    }

    /**
     * Uses the held item, naming it the way a client does so the server can check its own view of
     * the player's hand against the client's.
     *
     * @param itemId the item the player believes it is holding
     * @return this player
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer useHeldItem(String itemId) throws Exception {
        click(MouseButtonType.Right, MouseButtonState.Pressed, itemId);
        return click(MouseButtonType.Right, MouseButtonState.Released, itemId);
    }

    /**
     * Sets the slot that subsequent interactions report as active, without sending a packet.
     *
     * <p>This is the safe way to change the active slot. The server rejects a bare
     * {@link #selectSlot} with "Attempted to change the hotbar slot without an interaction" and
     * disconnects, because a real client only changes slots as part of an interaction.
     *
     * @param slot slot index
     * @return this player
     */
    public TestPlayer activeSlot(int slot) {
        activeSlot = slot;
        return this;
    }

    /**
     * Sends a hotbar-selection packet.
     *
     * <p><strong>The server disconnects the player unless this accompanies a real interaction</strong>
     * ("Attempted to change the hotbar slot without an interaction"), and an id the player does not
     * have gives "Invalid inventory section ID". Prefer {@link #activeSlot(int)} unless the
     * behaviour under test is the packet itself. Section ids come from the
     * {@code *_SECTION} constants on this class.
     *
     * @param inventorySectionId inventory section, e.g. {@link #HOTBAR_SECTION}
     * @param slot slot index within the section
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SetActiveSlot.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer selectSlot(int inventorySectionId, int slot) throws Exception {
        SetActiveSlot select = new SetActiveSlot();
        select.inventorySectionId = inventorySectionId;
        select.activeSlot = slot;
        send(select);
        activeSlot = slot;
        return this;
    }

    /**
     * Drops part or all of a stack.
     *
     * @param inventorySectionId inventory section
     * @param slot slot index within the section
     * @param quantity how many to drop
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(DropItemStack.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer dropItem(int inventorySectionId, int slot, int quantity) throws Exception {
        DropItemStack drop = new DropItemStack();
        drop.inventorySectionId = inventorySectionId;
        drop.slotId = slot;
        drop.quantity = quantity;
        send(drop);
        return this;
    }

    /**
     * Moves a stack between slots, optionally across sections.
     *
     * @param fromSectionId source section
     * @param fromSlot source slot
     * @param quantity how many to move
     * @param toSectionId destination section
     * @param toSlot destination slot
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(MoveItemStack.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer moveItem(int fromSectionId, int fromSlot, int quantity,
                               int toSectionId, int toSlot) throws Exception {
        MoveItemStack moveItem = new MoveItemStack();
        moveItem.fromSectionId = fromSectionId;
        moveItem.fromSlotId = fromSlot;
        moveItem.quantity = quantity;
        moveItem.toSectionId = toSectionId;
        moveItem.toSlotId = toSlot;
        send(moveItem);
        return this;
    }

    /**
     * Selects a hotbar slot.
     *
     * <p>Carries the same warning as {@link #selectSlot}: on its own, without an interaction to
     * justify it, the server disconnects the player. {@link #activeSlot(int)} is what most tests
     * want.
     *
     * @param slot slot index within the hotbar
     * @return this player
     * @throws Exception if the write fails
     */
    @SemanticAction
    @Sends(SetActiveSlot.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer selectHotbarSlot(int slot) throws Exception {
        return selectSlot(HOTBAR_SECTION, slot);
    }

    /**
     * Moves a stack between two slots of one section.
     *
     * @param inventorySectionId the section both slots are in
     * @param fromSlot source slot
     * @param toSlot destination slot
     * @param quantity how many to move
     * @return this player
     * @throws Exception if the write fails
     */
    @SemanticAction
    @Sends(MoveItemStack.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer swapSlots(int inventorySectionId, int fromSlot, int toSlot, int quantity)
            throws Exception {
        return moveItem(inventorySectionId, fromSlot, quantity, inventorySectionId, toSlot);
    }

    /**
     * Drops from the hotbar, which is where a player drops from without opening anything.
     *
     * @param slot hotbar slot index
     * @param quantity how many to drop
     * @return this player
     * @throws Exception if the write fails
     */
    @SemanticAction
    @Sends(DropItemStack.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer drop(int slot, int quantity) throws Exception {
        return dropItem(HOTBAR_SECTION, slot, quantity);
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
        send(ready);
        return this;
    }

    /**
     * Asks the server to restore a saved hotbar row.
     *
     * @param inventoryRow which row
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(LoadHotbar.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer loadHotbar(int inventoryRow) throws Exception {
        send(new LoadHotbar((byte) inventoryRow));
        return this;
    }

    /**
     * Asks the server to store the current hotbar as a row.
     *
     * @param inventoryRow which row
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SaveHotbar.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer saveHotbar(int inventoryRow) throws Exception {
        send(new SaveHotbar((byte) inventoryRow));
        return this;
    }

    /**
     * Deletes one of this player's map markers.
     *
     * @param markerId the marker to remove
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(RemoveMapMarker.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer removeMapMarker(String markerId) throws Exception {
        RemoveMapMarker remove = new RemoveMapMarker();
        remove.markerId = markerId;
        send(remove);
        return this;
    }

    /**
     * Sends the player's client-side preferences.
     *
     * <p>Takes the packet rather than eleven parameters: no recording shows which of these a client
     * actually varies, so naming them individually would dress a guess up as a modelled action.
     * Build one, set the fields the test cares about, and pass it.
     *
     * @param preferences the preferences to report
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SyncPlayerPreferences.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer syncPlayerPreferences(SyncPlayerPreferences preferences) throws Exception {
        send(preferences);
        return this;
    }

    /**
     * Turns the selection tool's trigger-volume overlay on or off.
     *
     * @param active whether volumes are shown
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SelectionToolShowTriggerVolumes.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer showTriggerVolumes(boolean active) throws Exception {
        SelectionToolShowTriggerVolumes show = new SelectionToolShowTriggerVolumes();
        show.active = active;
        send(show);
        return this;
    }

    /**
     * Discards an item straight from the creative menu.
     *
     * @param itemId the item
     * @param quantity how many
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(DropCreativeItem.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer dropCreativeItem(String itemId, int quantity) throws Exception {
        DropCreativeItem drop = new DropCreativeItem();
        drop.item = itemQuantity(itemId, quantity);
        send(drop);
        return this;
    }

    /**
     * Runs a whole-section inventory operation, such as sorting or quick-stacking.
     *
     * @param inventorySectionId the section to act on
     * @param actionType which operation
     * @param actionData the operation's parameter, whose meaning depends on the type
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(InventoryAction.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer inventoryAction(int inventorySectionId, InventoryActionType actionType,
                                      int actionData) throws Exception {
        InventoryAction action = new InventoryAction();
        action.inventorySectionId = inventorySectionId;
        action.inventoryActionType = actionType;
        action.actionData = (byte) actionData;
        send(action);
        return this;
    }

    /**
     * Puts an item into a slot from the creative menu.
     *
     * @param inventorySectionId destination section
     * @param slot destination slot
     * @param itemId the item
     * @param quantity how many
     * @param override whether an occupied slot is replaced
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SetCreativeItem.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer setCreativeItem(int inventorySectionId, int slot, String itemId, int quantity,
                                      boolean override) throws Exception {
        SetCreativeItem set = new SetCreativeItem();
        set.inventorySectionId = inventorySectionId;
        set.slotId = slot;
        set.item = itemQuantity(itemId, quantity);
        set.override = override;
        send(set);
        return this;
    }

    /**
     * Takes an item from the creative menu and lets the server pick where it lands.
     *
     * @param itemId the item
     * @param quantity how many
     * @param moveType where the server should prefer to put it
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SmartGiveCreativeItem.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer smartGiveCreativeItem(String itemId, int quantity, SmartMoveType moveType)
            throws Exception {
        SmartGiveCreativeItem give = new SmartGiveCreativeItem();
        give.item = itemQuantity(itemId, quantity);
        give.moveType = moveType;
        send(give);
        return this;
    }

    /**
     * Moves a stack out of a slot and lets the server pick the destination, which is what a
     * shift-click does.
     *
     * @param fromSectionId source section
     * @param fromSlot source slot
     * @param quantity how many to move
     * @param moveType where the server should prefer to put it
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SmartMoveItemStack.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer smartMoveItem(int fromSectionId, int fromSlot, int quantity,
                                    SmartMoveType moveType) throws Exception {
        SmartMoveItemStack move = new SmartMoveItemStack();
        move.fromSectionId = fromSectionId;
        move.fromSlotId = fromSlot;
        move.quantity = quantity;
        move.moveType = moveType;
        send(move);
        return this;
    }

    /**
     * Switches the hotbar to the block set an item belongs to.
     *
     * @param itemId the item whose set is wanted
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SwitchHotbarBlockSet.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer switchHotbarBlockSet(String itemId) throws Exception {
        SwitchHotbarBlockSet switchSet = new SwitchHotbarBlockSet();
        switchSet.itemId = itemId;
        send(switchSet);
        return this;
    }

    private static ItemQuantity itemQuantity(String itemId, int quantity) {
        ItemQuantity item = new ItemQuantity();
        item.itemId = itemId;
        item.quantity = quantity;
        return item;
    }

    /**
     * Asks the server what values a command argument accepts, which is how the client fills in
     * suggestions for a server-defined argument type.
     *
     * @param argTypeId the argument type being completed
     * @param partial what has been typed so far
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ArgValuesRequest.class)
    @Uncalibrated(area = "chat")
    public TestPlayer requestArgValues(String argTypeId, String partial) throws Exception {
        ArgValuesRequest request = new ArgValuesRequest();
        request.argTypeId = argTypeId;
        request.partial = partial;
        send(request);
        return this;
    }

    /**
     * Asks for completions of a partially typed command.
     *
     * @param command the command line so far
     * @param cursorPosition where the caret sits within it
     * @param selectedVariant which overload the client has highlighted
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(CommandSuggestionsRequest.class)
    @Uncalibrated(area = "chat")
    public TestPlayer requestCommandSuggestions(String command, int cursorPosition,
                                                int selectedVariant) throws Exception {
        CommandSuggestionsRequest request = new CommandSuggestionsRequest();
        request.command = command;
        request.cursorPosition = cursorPosition;
        request.selectedVariant = selectedVariant;
        send(request);
        return this;
    }

    /**
     * Reports something that happened on a server-defined UI page.
     *
     * @param type what happened
     * @param data the payload the page attaches to it
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(CustomPageEvent.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer customPageEvent(CustomPageEventType type, String data) throws Exception {
        CustomPageEvent event = new CustomPageEvent();
        event.type = type;
        event.data = data;
        send(event);
        return this;
    }

    /**
     * Runs a command a server-defined UI page exposes.
     *
     * @param pageId the page
     * @param commandId the command on it
     * @param param the command's argument, or null when it takes none
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ExecuteServersidePageCommand.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer executePageCommand(String pageId, String commandId, UIDataValue param)
            throws Exception {
        ExecuteServersidePageCommand execute = new ExecuteServersidePageCommand();
        execute.pageId = pageId;
        execute.commandId = commandId;
        execute.param = param;
        send(execute);
        return this;
    }

    /**
     * Tells the server which language the client is displaying, so server messages come back
     * translated to match.
     *
     * @param language a language tag such as {@code en_US}
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(UpdateLanguage.class)
    @Uncalibrated(area = "chat")
    public TestPlayer updateLanguage(String language) throws Exception {
        UpdateLanguage update = new UpdateLanguage();
        update.language = language;
        send(update);
        return this;
    }

    /**
     * Asks the server to open a window.
     *
     * <p>Not marked a semantic action: the window kind is a protocol enum, and there is no world
     * unit that stands in for it.
     *
     * @param type which kind of window
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(ClientOpenWindow.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer openWindow(WindowType type) throws Exception {
        ClientOpenWindow open = new ClientOpenWindow();
        open.type = type;
        send(open);
        return this;
    }

    /**
     * Closes an open window.
     *
     * @param windowId the window's id, as the server assigned it
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(CloseWindow.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer closeWindow(int windowId) throws Exception {
        CloseWindow close = new CloseWindow();
        close.id = windowId;
        send(close);
        return this;
    }

    /**
     * Performs an action inside an open window — crafting, sorting, selecting a slot.
     *
     * @param windowId the window to act on
     * @param action what to do
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SendWindowAction.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer sendWindowAction(int windowId, WindowAction action) throws Exception {
        SendWindowAction packet = new SendWindowAction();
        packet.id = windowId;
        packet.action = action;
        send(packet);
        return this;
    }

    /**
     * Selects a slot inside an open window.
     *
     * @param windowId the window
     * @param slot the slot within it
     * @return this player
     * @throws Exception if the write fails
     */
    @SemanticAction
    @Sends(SendWindowAction.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer clickWindowSlot(int windowId, int slot) throws Exception {
        SelectSlotAction select = new SelectSlotAction();
        select.slot = slot;
        return sendWindowAction(windowId, select);
    }

    /**
     * Gets off whatever the player is riding.
     *
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(DismountNPC.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer dismount() throws Exception {
        send(new DismountNPC());
        return this;
    }

    /**
     * Reports the client's view of its interaction chains, which is how it keeps long multi-step
     * interactions in step with the server.
     *
     * <p>Takes the protocol structs directly: a chain carries eighteen fields whose population no
     * recording covers, so there is nothing to model them as yet.
     *
     * @param updates the chains to report
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SyncInteractionChains.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer syncInteractionChains(SyncInteractionChain... updates) throws Exception {
        SyncInteractionChains sync = new SyncInteractionChains();
        sync.updates = updates;
        send(sync);
        return this;
    }

    /**
     * Moves whatever the player is riding, which the client drives rather than the server.
     *
     * @param x world x
     * @param y world y
     * @param z world z
     * @param yawDegrees the mount's heading
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(MountMovement.class)
    @Uncalibrated(area = "movement")
    public TestPlayer mountMoveTo(double x, double y, double z, float yawDegrees) throws Exception {
        MountMovement movement = new MountMovement();
        movement.absolutePosition = new com.hypixel.hytale.protocol.Position(x, y, z);
        movement.bodyOrientation = new com.hypixel.hytale.protocol.Direction(
            (float) Math.toRadians(yawDegrees), 0f, 0f);
        movement.movementStates = MovementSimulator.running();
        send(movement);
        return this;
    }

    /**
     * Plays an emote.
     *
     * @param emoteId the emote to play
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(PlayEmote.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer emote(String emoteId) throws Exception {
        send(new PlayEmote(emoteId));
        return this;
    }

    /**
     * Asks the server to pause or resume, which only a client with the authority to do so may.
     *
     * @param paused whether the world should be paused
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(SetPaused.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer setPaused(boolean paused) throws Exception {
        SetPaused pause = new SetPaused();
        pause.paused = paused;
        send(pause);
        return this;
    }

    /**
     * Drops a marker on the world map.
     *
     * <p>The position is the map's two horizontal axes; the map carries no height, which is why
     * there is no y here and why {@link #removeMapMarker} deletes by id rather than by position.
     *
     * @param x map x
     * @param z map z
     * @param name the marker's label
     * @param markerImage the icon to draw it with
     * @param tintColor the icon's tint, or null for the default
     * @param shared whether other players see it
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(CreateUserMarker.class)
    @Uncalibrated(area = "worldmap")
    public TestPlayer createMapMarker(float x, float z, String name, String markerImage,
                                      Color tintColor, boolean shared) throws Exception {
        CreateUserMarker marker = new CreateUserMarker();
        marker.x = x;
        marker.z = z;
        marker.name = name;
        marker.markerImage = markerImage;
        marker.tintColor = tintColor;
        marker.shared = shared;
        send(marker);
        return this;
    }

    /**
     * Asks to be teleported to one of the map's markers. The server decides whether the player may.
     *
     * @param markerId the marker to travel to
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(TeleportToWorldMapMarker.class)
    @Uncalibrated(area = "worldmap")
    public TestPlayer teleportToMapMarker(String markerId) throws Exception {
        TeleportToWorldMapMarker teleport = new TeleportToWorldMapMarker();
        teleport.id = markerId;
        send(teleport);
        return this;
    }

    /**
     * Asks to be teleported to a point on the map, which the server resolves to a height itself.
     *
     * @param x map x
     * @param y map y, which is the horizontal axis this class calls z elsewhere
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(TeleportToWorldMapPosition.class)
    @Uncalibrated(area = "worldmap")
    public TestPlayer teleportToMapPosition(int x, int y) throws Exception {
        TeleportToWorldMapPosition teleport = new TeleportToWorldMapPosition();
        teleport.x = x;
        teleport.y = y;
        send(teleport);
        return this;
    }

    /**
     * Reports whether the client is showing the world map, which is how the server knows to keep
     * its map data current.
     *
     * @param visible whether the map is on screen
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(UpdateWorldMapVisible.class)
    @Uncalibrated(area = "worldmap")
    public TestPlayer worldMapVisible(boolean visible) throws Exception {
        UpdateWorldMapVisible update = new UpdateWorldMapVisible();
        update.visible = visible;
        send(update);
        return this;
    }

    /**
     * Asks for the model an actor in a machinima scene is played by.
     *
     * @param modelId the model wanted
     * @param sceneName the scene the actor belongs to
     * @param actorName the actor within it
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(RequestMachinimaActorModel.class)
    @Uncalibrated(area = "media")
    public TestPlayer requestMachinimaActorModel(String modelId, String sceneName, String actorName)
            throws Exception {
        RequestMachinimaActorModel request = new RequestMachinimaActorModel();
        request.modelId = modelId;
        request.sceneName = sceneName;
        request.actorName = actorName;
        send(request);
        return this;
    }

    /**
     * Reports an edit to a machinima scene.
     *
     * <p>The scene itself travels as an opaque blob whose encoding nothing observed describes, so
     * it is passed through rather than modelled.
     *
     * @param player the player the edit is attributed to
     * @param sceneName the scene being edited
     * @param frame the frame the edit sits on
     * @param updateType what kind of edit it is
     * @param scene the encoded scene
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(UpdateMachinimaScene.class)
    @Uncalibrated(area = "media")
    public TestPlayer updateMachinimaScene(String player, String sceneName, float frame,
                                           SceneUpdateType updateType, byte[] scene)
            throws Exception {
        UpdateMachinimaScene update = new UpdateMachinimaScene();
        update.player = player;
        update.sceneName = sceneName;
        update.frame = frame;
        update.updateType = updateType;
        update.scene = scene;
        send(update);
        return this;
    }

    /**
     * Sends a frame of encoded voice chat.
     *
     * <p>The payload is Opus, and the sequence number and timestamp are the client's own — nothing
     * observed says at what cadence a client emits these or how it numbers them, so a test that
     * sends one frame is not sending what a talking player sends.
     *
     * @param sequenceNumber the frame's position in the stream
     * @param timestamp the client's timestamp for it
     * @param opusData the encoded audio
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(VoiceData.class)
    @Uncalibrated(area = "media")
    public TestPlayer voiceData(int sequenceNumber, int timestamp, byte[] opusData)
            throws Exception {
        VoiceData voice = new VoiceData();
        voice.sequenceNumber = (short) sequenceNumber;
        voice.timestamp = timestamp;
        voice.opusData = opusData;
        send(voice);
        return this;
    }

    /**
     * Opens an auxiliary stream of the given kind.
     *
     * @param type which kind of stream
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(StreamOpen.class)
    @Uncalibrated(area = "media")
    public TestPlayer openStream(StreamType type) throws Exception {
        StreamOpen open = new StreamOpen();
        open.type = type;
        send(open);
        return this;
    }

    /**
     * Asks to enter or leave the detached fly camera, which the server grants or refuses.
     *
     * @param entering true to ask for the camera, false to give it up
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(RequestFlyCameraMode.class)
    @Uncalibrated(area = "media")
    public TestPlayer requestFlyCameraMode(boolean entering) throws Exception {
        RequestFlyCameraMode request = new RequestFlyCameraMode();
        request.entering = entering;
        send(request);
        return this;
    }

    /**
     * The asset editor's to-server surface, sent as this player.
     *
     * @return this player's asset editor facade
     */
    public AssetEditorTool assetEditor() {
        if (assetEditor == null) {
            assetEditor = new AssetEditorTool(this);
        }
        return assetEditor;
    }

    /**
     * The builder tools' to-server surface, sent as this player.
     *
     * @return this player's builder tool facade
     */
    public BuilderTool builderTools() {
        if (builderTools == null) {
            builderTools = new BuilderTool(this);
        }
        return builderTools;
    }

    /**
     * The trigger volume tool's to-server surface, sent as this player.
     *
     * @return this player's trigger volume facade
     */
    public TriggerVolumeTool triggerVolumes() {
        if (triggerVolumes == null) {
            triggerVolumes = new TriggerVolumeTool(this);
        }
        return triggerVolumes;
    }

    /**
     * Sends any to-server packet as this player.
     *
     * <p>The typed helpers cover the common actions; this is the escape hatch for the rest of the
     * protocol without having to modify the testkit.
     *
     * @param packet a packet registered in the to-server id space
     * @throws Exception if the packet is not a to-server packet, or the write fails
     */
    public void send(Packet packet) throws Exception {
        PacketRegistry.PacketInfo info = PacketRegistry.getToServerPacketById(packet.getId());
        if (info == null) {
            throw new IllegalStateException("No to-server packet registered for id " + packet.getId());
        }
        ByteBuf out = Unpooled.buffer();
        PacketIO.writeFramedPacketWithInfo(packet, info, out, UnpooledByteBufAllocator.DEFAULT,
            PacketStatsRecorder.NOOP);
        gameStream.writeAndFlush(out).sync();
    }

    @Override
    public void close() {
        try {
            quicChannel.close().await(5, TimeUnit.SECONDS);
            udpChannel.close().await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            group.shutdownGracefully(0, 1, TimeUnit.SECONDS);
        }
    }

    /** Names of every packet the server has sent, in order. */
    public java.util.List<String> inboundPacketNames() {
        return java.util.List.copyOf(inbound);
    }

    /** Text of every {@code ServerMessage} the server has sent, including command replies. */
    public java.util.List<String> serverMessages() {
        return java.util.List.copyOf(messages);
    }

    /**
     * Every decoded packet the server has sent, in order, for assertions on specific types.
     *
     * <p>Payloads larger than 64 KiB are not decoded — the asset stream sent during login runs to
     * hundreds of kilobytes per packet. Those still appear in {@link #inboundPacketNames()}.
     *
     * @return decoded inbound packets
     */
    public java.util.List<Packet> receivedPackets() {
        return java.util.List.copyOf(decoded);
    }

    /**
     * The decoded packets of one type the server has sent.
     *
     * @param <T> packet type
     * @param type packet class to filter by
     * @return matching packets, in order
     */
    public <T extends Packet> java.util.List<T> receivedPackets(Class<T> type) {
        java.util.List<T> matches = new java.util.ArrayList<>();
        for (Packet packet : receivedPackets()) {
            if (type.isInstance(packet)) {
                matches.add(type.cast(packet));
            }
        }
        return matches;
    }

    /**
     * Answers the server's keepalive so a long-lived connection is not treated as unresponsive.
     * Best effort: the ping carries no type, so every reply is sent as {@link PongType#Tick}.
     */
    private void replyToPing(Ping ping) {
        try {
            pong(ping.id, ping.time, PongType.Tick, 0);
        } catch (Exception ignored) {
            // A failed pong is not worth failing a test over; the connection will show it.
        }
    }

    /** Flattens a server message into its translation ids and literal text. */
    private static String render(com.hypixel.hytale.protocol.FormattedMessage message) {
        if (message == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        if (message.messageId != null) {
            sb.append(message.messageId);
        }
        if (message.rawText != null) {
            sb.append(message.rawText);
        }
        if (message.children != null) {
            for (com.hypixel.hytale.protocol.FormattedMessage child : message.children) {
                sb.append(render(child));
            }
        }
        return sb.toString();
    }

    private final java.util.List<String> inbound = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
    private final java.util.List<String> messages = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
    private final java.util.List<Packet> decoded = java.util.Collections.synchronizedList(new java.util.ArrayList<>());

    // Movement packets carry an absolute position, so the last one sent has to be remembered for
    // lookAt() to turn in place rather than teleport to the origin.
    private volatile double posX;
    private volatile double posY;
    private volatile double posZ;
    private volatile float yaw;
    private volatile float pitch;
    private volatile boolean positionKnown;
    private volatile int activeSlot;

    private AssetEditorTool assetEditor;
    private BuilderTool builderTools;
    private TriggerVolumeTool triggerVolumes;

    @io.netty.channel.ChannelHandler.Sharable
    private static final class Discard extends ChannelInboundHandlerAdapter {
        @Override
        public void channelRead(ChannelHandlerContext ctx, Object msg) {
            io.netty.util.ReferenceCountUtil.release(msg);
        }
    }

    private final class Recorder extends ChannelInboundHandlerAdapter {
        private final ByteBuf acc = Unpooled.buffer();

        @Override
        public void channelRead(ChannelHandlerContext ctx, Object msg) {
            if (!(msg instanceof ByteBuf in)) {
                io.netty.util.ReferenceCountUtil.release(msg);
                return;
            }
            acc.writeBytes(in);
            in.release();
            while (acc.readableBytes() >= 8) {
                acc.markReaderIndex();
                int len = acc.readIntLE();
                int id = acc.readIntLE();
                if (len < 0 || acc.readableBytes() < len) {
                    acc.resetReaderIndex();
                    break;
                }
                int payloadStart = acc.readerIndex();
                PacketRegistry.PacketInfo info = PacketRegistry.getToClientPacketById(id);
                inbound.add(info == null ? "<id " + id + ">" : info.name());

                // Asset payloads run to hundreds of kilobytes each and nothing asserts on them, so
                // only smaller packets are decoded. Names are always recorded.
                if (info != null && len <= MAX_DECODED_PAYLOAD) {
                    try {
                        Packet packet = PacketIO.readFramedPacketWithInfo(
                            acc.slice(payloadStart, len), len,
                            UnpooledByteBufAllocator.DEFAULT, info, PacketStatsRecorder.NOOP);
                        decoded.add(packet);
                        if (packet instanceof com.hypixel.hytale.protocol.packets.interface_.ServerMessage message) {
                            messages.add(render(message.message));
                        } else if (packet instanceof Ping ping) {
                            replyToPing(ping);
                        }
                    } catch (Throwable t) {
                        inbound.add("<undecodable " + info.name() + ": " + t + ">");
                    }
                }
                acc.readerIndex(payloadStart);
                acc.skipBytes(len);
            }
            acc.discardReadBytes();
        }
    }
}
