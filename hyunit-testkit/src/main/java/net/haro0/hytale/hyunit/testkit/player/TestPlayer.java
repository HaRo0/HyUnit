package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.PacketRegistry;
import com.hypixel.hytale.protocol.PlayerSkin;
import com.hypixel.hytale.protocol.io.PacketIO;
import com.hypixel.hytale.protocol.io.PacketStatsRecorder;
import com.hypixel.hytale.protocol.packets.auth.ConnectAccept;
import com.hypixel.hytale.protocol.packets.connection.Ping;
import com.hypixel.hytale.protocol.packets.connection.PongType;
import com.hypixel.hytale.protocol.packets.connection.RequestInsecurePlayerOptions;
import com.hypixel.hytale.protocol.packets.player.JoinWorld;
import com.hypixel.hytale.server.core.NameMatching;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.player.tools.AssetEditorTool;
import net.haro0.hytale.hyunit.testkit.player.tools.BuilderTool;
import net.haro0.hytale.hyunit.testkit.player.tools.TriggerVolumeTool;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.buffer.UnpooledByteBufAllocator;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandler.Sharable;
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
import io.netty.util.ReferenceCountUtil;
import org.joml.Vector3d;

import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.HashSet;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/**
 * A simulated player that connects to the in-process test server over QUIC and
 * completes the insecure/development login, so tests can exercise code paths that
 * require a real player — commands, inventories, interactions.
 *
 * <p>Everything needed is on the Hytale server jar: it bundles Netty's QUIC codec,
 * BoringSSL and the platform natives, so there is no extra dependency.
 *
 * <p>What lives here is lifecycle and identity. Everything the player <em>does</em> is on a facade,
 * and every facade returns this player, so a hop never breaks a chain: {@link #movement()},
 * {@link #interaction()}, {@link #inventory()}, {@link #ui()}, {@link #chat()}, {@link #session()},
 * {@link #worldMap()} and {@link #media()} for core play, {@link #assetEditor()},
 * {@link #builderTools()} and {@link #triggerVolumes()} for the in-game tooling. Anything phrased
 * in a facade's own vocabulary belongs there, the actions that read as intent included:
 * {@code movement().moveForward(5)}, {@code interaction().attack()}, {@code inventory().drop(0, 1)}.
 *
 * <p>{@link #inbox()} is the other direction — what the server has sent, and the waits that return
 * a packet rather than merely reporting that one arrived.
 *
 * <p>{@link #grantPermissions} is the one member here that neither sends nor reads: it writes
 * server-side state for this player's uuid, which is the same subject as {@link #playerRef()} and
 * {@link #component} and belongs beside them rather than behind a facade named after packets it
 * does not send.
 */
public final class TestPlayer implements AutoCloseable {

    private static final int MAX_DECODED_PAYLOAD = 64 * 1024;

    private final String username;
    private final UUID uuid;
    private final NioEventLoopGroup group;
    private final Channel udpChannel;
    private final QuicChannel quicChannel;
    private final Inbox inbox;

    PlayerSkin skin;

    /**
     * The slot interactions report as active. Shared between {@link InventorySends}, which sets it,
     * and {@link InteractionSends}, which stamps it onto every mouse gesture.
     */
    volatile int activeSlot;

    private QuicStreamChannel gameStream;

    private MovementSends movement;
    private InteractionSends interaction;
    private InventorySends inventory;
    private UiSends ui;
    private ChatSends chat;
    private SessionSends session;
    private WorldMapSends worldMap;
    private MediaSends media;
    private AssetEditorTool assetEditor;
    private BuilderTool builderTools;
    private TriggerVolumeTool triggerVolumes;

    private TestPlayer(String username, UUID uuid, NioEventLoopGroup group,
                             Channel udpChannel, QuicChannel quicChannel) {
        this.username = username;
        this.uuid = uuid;
        this.inbox = new Inbox(username);
        this.skin = SessionSends.cachedSkin(uuid).orElseGet(SessionSends::defaultSkin);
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

    public String username() {
        return username;
    }

    public UUID uuid() {
        return uuid;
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

    /**
     * A live component of this player's entity, read on the world thread.
     *
     * @param <T> component type
     * @param type the component type to fetch
     * @return the component, or null if the player has no entity or no such component
     */
    public <T extends Component<EntityStore>> T component(ComponentType<EntityStore, T> type) {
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
    public Vector3d position() {
        TransformComponent transform = component(TransformComponent.getComponentType());
        return transform == null ? null : new Vector3d(transform.getPosition());
    }

    /**
     * Grants permission nodes to this player. Without this, commands are refused with
     * {@code server.commands.parsing.error.noPermissionForCommand} — a freshly connected
     * player has no permissions at all.
     */
    public TestPlayer grantPermissions(String... nodes) {
        var module = PermissionsModule.get();
        if (module == null) {
            throw new IllegalStateException("PermissionsModule is not loaded");
        }
        var provider = module.getFirstPermissionProvider();
        if (provider == null) {
            throw new IllegalStateException("no PermissionProvider is registered");
        }
        provider.addUserPermissions(uuid, new HashSet<>(Arrays.asList(nodes)));
        return this;
    }

    /**
     * The movement surface: absolute moves, turning in place, walking a path, riding, and the
     * actions that say the same thing in world units.
     *
     * @return this player's movement facade
     */
    public MovementSends movement() {
        if (movement == null) {
            movement = new MovementSends(this);
        }
        return movement;
    }

    /**
     * The interaction surface: mouse gestures, block placement, emotes and client-side state.
     *
     * @return this player's interaction facade
     */
    public InteractionSends interaction() {
        if (interaction == null) {
            interaction = new InteractionSends(this);
        }
        return interaction;
    }

    /**
     * The inventory surface: slots, stacks, hotbar rows and the creative menu.
     *
     * @return this player's inventory facade
     */
    public InventorySends inventory() {
        if (inventory == null) {
            inventory = new InventorySends(this);
        }
        return inventory;
    }

    /**
     * The sends for server-opened surfaces: windows and server-defined pages.
     *
     * @return this player's UI facade
     */
    public UiSends ui() {
        if (ui == null) {
            ui = new UiSends(this);
        }
        return ui;
    }

    /**
     * The chat and command sends, including completion requests.
     *
     * @return this player's chat facade
     */
    public ChatSends chat() {
        if (chat == null) {
            chat = new ChatSends(this);
        }
        return chat;
    }

    /**
     * The connection and session sends: the login stages, the keepalive reply, the disconnect
     * notice and the server-access controls.
     *
     * @return this player's session facade
     */
    public SessionSends session() {
        if (session == null) {
            session = new SessionSends(this);
        }
        return session;
    }

    /**
     * The world map sends: markers, map teleports and map visibility.
     *
     * @return this player's world map facade
     */
    public WorldMapSends worldMap() {
        if (worldMap == null) {
            worldMap = new WorldMapSends(this);
        }
        return worldMap;
    }

    /**
     * The audio, video and machinima sends.
     *
     * @return this player's media facade
     */
    public MediaSends media() {
        if (media == null) {
            media = new MediaSends(this);
        }
        return media;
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
     * What the server has sent this player: every packet with the moment it arrived, the message
     * text, and the waits that return a packet rather than merely reporting one arrived.
     *
     * @return this player's inbound stream
     */
    public Inbox inbox() {
        return inbox;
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

    private void login() throws Exception {
        session().sendConnect();

        // Sending ahead of the server's handler transitions is rejected as an unexpected packet.
        awaitLoginStage(RequestInsecurePlayerOptions.class, 30_000);

        session().sendPlayerOptions();

        awaitLoginStage(ConnectAccept.class, 30_000);

        session().requestAssets();
        session().viewRadius(2);
        session().setupFinalize();

        // ClientReady is unexpected until the server has moved the player into the world, which
        // takes longer when it is reusing an existing player's saved data.
        awaitLoginStage(JoinWorld.class, 60_000);

        session().clientReady(true, false);
    }

    /** Blocks until the server reaches a login stage, or fails naming everything that did arrive. */
    private void awaitLoginStage(Class<? extends Packet> type, long timeoutMillis)
            throws InterruptedException {
        if (!awaitDrivingTheWorld(() -> inbox.has(type), timeoutMillis)) {
            throw new AssertionError("'" + username + "' timed out after " + timeoutMillis
                + "ms waiting for " + type.getSimpleName() + " during login. received="
                + inbox.names() + ", serverMessages=" + inbox.messages());
        }
    }

    /** Waits for the join to complete, then reports the readiness a real client reports. */
    private void awaitJoined(long timeoutMillis) throws InterruptedException {
        if (!awaitDrivingTheWorld(this::isJoined, timeoutMillis)) {
            throw new AssertionError("Player '" + username + "' did not join within "
                + timeoutMillis + "ms");
        }
        try {
            session().clientReady(true, true);
            // A real client's first movement packet reports idle. Without one the player has no
            // movement state, and other clients render it mid-stride.
            Vector3d at = position();
            if (at != null) {
                movement().moveTo(at.x, at.y, at.z);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to signal gameplay readiness", e);
        }
    }

    /**
     * Polls {@code done}, driving a world that is not ticking on its own.
     *
     * <p>Joining depends on world-thread progress: {@code World.addPlayer} finishes through
     * {@code thenApplyAsync(..., world)}, and the world executor's queue is only drained by
     * {@code World.tick}. On a world whose base ticking has been stopped, the join — and the
     * server-side work behind every packet the login waits on — would otherwise stall until the
     * server's 30-second timeout disconnects the client. This is why a login drives ticks and the
     * waits on {@link Inbox} do not: a login has to survive whatever a test did to the world, while
     * a test's own wait must not silently advance it.
     */
    private boolean awaitDrivingTheWorld(BooleanSupplier done, long timeoutMillis)
            throws InterruptedException {
        long deadline = System.nanoTime() + timeoutMillis * 1_000_000L;
        TestWorld testWorld = TestServer.get().world();
        World world = testWorld == null ? null : testWorld.raw();
        WorldTicker ticker = testWorld == null ? null : testWorld.ticker();
        long lastTick = world == null ? 0 : world.getTick();
        long lastProgressNanos = System.nanoTime();

        while (!done.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                return false;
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
            Thread.sleep(10);
        }
        return true;
    }

    /**
     * Answers the server's keepalive so a long-lived connection is not treated as unresponsive.
     * Best effort: the ping carries no type, so every reply is sent as {@link PongType#Tick}.
     */
    private void replyToPing(Ping ping) {
        try {
            session().pong(ping.id, ping.time, PongType.Tick, 0);
        } catch (Exception ignored) {
            // A failed pong is not worth failing a test over; the connection will show it.
        }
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

    @Sharable
    private static final class Discard extends ChannelInboundHandlerAdapter {
        @Override
        public void channelRead(ChannelHandlerContext ctx, Object msg) {
            ReferenceCountUtil.release(msg);
        }
    }

    private final class Recorder extends ChannelInboundHandlerAdapter {
        private final ByteBuf acc = Unpooled.buffer();

        @Override
        public void channelRead(ChannelHandlerContext ctx, Object msg) {
            if (!(msg instanceof ByteBuf in)) {
                ReferenceCountUtil.release(msg);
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
                record(PacketRegistry.getToClientPacketById(id), id, len, payloadStart);
                acc.readerIndex(payloadStart);
                acc.skipBytes(len);
            }
            acc.discardReadBytes();
        }

        /**
         * Records one framed packet. Asset payloads run to hundreds of kilobytes each and nothing
         * asserts on them, so only smaller ones are decoded; every packet is recorded by name
         * whether or not it was.
         */
        private void record(PacketRegistry.PacketInfo info, int id, int len, int payloadStart) {
            if (info == null) {
                inbox.record("<id " + id + ">", null);
                return;
            }
            if (len > MAX_DECODED_PAYLOAD) {
                inbox.record(info.name(), null);
                return;
            }
            try {
                Packet packet = PacketIO.readFramedPacketWithInfo(
                    acc.slice(payloadStart, len), len,
                    UnpooledByteBufAllocator.DEFAULT, info, PacketStatsRecorder.NOOP);
                inbox.record(info.name(), packet);
                if (packet instanceof Ping ping) {
                    replyToPing(ping);
                }
            } catch (Throwable t) {
                inbox.record("<undecodable " + info.name() + ": " + t + ">", null);
            }
        }
    }
}
