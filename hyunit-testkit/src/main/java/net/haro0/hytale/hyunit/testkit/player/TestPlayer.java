package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.PacketRegistry;
import com.hypixel.hytale.protocol.io.PacketIO;
import com.hypixel.hytale.protocol.io.PacketStatsRecorder;
import com.hypixel.hytale.protocol.packets.auth.ConnectAccept;
import com.hypixel.hytale.protocol.packets.connection.Ping;
import com.hypixel.hytale.protocol.packets.connection.RequestInsecurePlayerOptions;
import com.hypixel.hytale.protocol.packets.connection.ServerDisconnect;
import com.hypixel.hytale.protocol.packets.player.ClientTeleport;
import com.hypixel.hytale.protocol.packets.player.JoinWorld;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;
import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.internal.WorldSettle;
import net.haro0.hytale.hyunit.testkit.units.PongKind;
import net.haro0.hytale.hyunit.testkit.units.Skin;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.buffer.UnpooledByteBufAllocator;
import io.netty.channel.ChannelFuture;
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
 * <p>This class holds identity and lifecycle. Everything else is a facade, and each facade is one
 * relationship with the server:
 *
 * <ul>
 *   <li>{@code Bot*} — what the bot <strong>sends</strong>: {@link #movement()},
 *       {@link #interaction()}, {@link #inventory()}, {@link #ui()}, {@link #chat()},
 *       {@link #session()}, {@link #worldMap()} and {@link #media()} for core play,
 *       {@link #assetEditor()}, {@link #builderTools()}, {@link #triggerVolumes()} and
 *       {@link #pointTools()} for the in-game tooling.</li>
 *   <li>{@link Inbox} — what the server <strong>sends the bot</strong>, reached by {@link #inbox()}.
 *       </li>
 *   <li>{@link PlayerOnServer} — what the server <strong>holds</strong> for the bot, reached by
 *       {@link #onServer()} and read without the protocol at all.</li>
 * </ul>
 *
 * <p>That last one is the distinction worth keeping straight. {@code movement().moveTo(x, y, z)}
 * asks the server to move the bot and the server may decline; {@code onServer().position()} says
 * where the bot actually is. One is what the bot claimed, the other is what is true.
 *
 * <p>Every facade returns this player, so a hop never breaks a chain, and anything phrased in a
 * facade's own vocabulary belongs there — the actions that read as intent included:
 * {@code movement().moveForward(5)}, {@code interaction().attack()}, {@code inventory().drop(0, 1)}.
 */
public final class TestPlayer implements AutoCloseable {

    private static final long JOIN_TELEPORT_GRACE_MILLIS = 5_000;

    private static final int MAX_DECODED_PAYLOAD = 64 * 1024;

    private final String username;
    private final UUID uuid;
    private final NioEventLoopGroup group;
    private final Channel udpChannel;
    private final QuicChannel quicChannel;
    private final Inbox inbox;

    Skin skin;

    /**
     * The slot interactions report as active. Shared between {@link BotInventory}, which sets it,
     * and {@link BotInteraction}, which stamps it onto every mouse gesture.
     */
    volatile int activeSlot;

    private QuicStreamChannel gameStream;

    private PlayerOnServer onServer;
    // Eager and final: the inbound handler reaches this from the netty thread to ack teleports,
    // and a lazy accessor would race the test thread into two facades with two believed positions.
    private final BotMovement movement = new BotMovement(this);
    private BotInteraction interaction;
    private BotInventory inventory;
    private BotUi ui;
    private BotChat chat;
    private BotSession session;
    private BotWorldMap worldMap;
    private BotMedia media;
    private BotAssetEditor assetEditor;
    private BotBuilderTool builderTools;
    private BotTriggerVolume triggerVolumes;
    private BotPointTool pointTools;

    private TestPlayer(String username, UUID uuid, NioEventLoopGroup group,
                             Channel udpChannel, QuicChannel quicChannel) {
        this.username = username;
        this.uuid = uuid;
        this.inbox = new Inbox(username);
        this.skin = BotSession.cachedSkin(uuid).orElseGet(BotSession::defaultSkin);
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
            client.awaitJoinTeleport();
            return client;
        } catch (Throwable t) {
            client.close();
            throw t;
        }
    }

    /**
     * Connects a player under a fresh uuid, with the default timeout.
     *
     * @param username the name the player joins under
     * @return the connected player
     * @throws Exception if the connection or login fails
     * @throws AssertionError if the login does not complete within sixty seconds
     */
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

    /**
     * The name this bot joined under.
     *
     * <p>The bot's own belief, not the server's record. They agree unless something server-side
     * renamed the player; asking the server what it calls this player means going through
     * {@code onServer().playerRef()}.
     *
     * @return the username
     */
    public String username() {
        return username;
    }

    /**
     * The uuid this bot claimed at login.
     *
     * <p>Reusing one across runs means the server may have saved player data for it, which changes
     * the login sequence — it is the reason a fixed uuid behaves differently from a fresh one.
     *
     * @return the uuid
     */
    public UUID uuid() {
        return uuid;
    }

    /**
     * What the server holds for this player — its position, its components, its permissions —
     * read without the protocol. Nothing here is a packet, so nothing here can be declined.
     *
     * @return this player's server-side view
     */
    public PlayerOnServer onServer() {
        if (onServer == null) {
            onServer = new PlayerOnServer(this);
        }
        return onServer;
    }

    /**
     * The movement surface: absolute moves, turning in place, walking a path, riding, and the
     * actions that say the same thing in world units.
     *
     * @return this player's movement facade
     */
    public BotMovement movement() {
        return movement;
    }

    /**
     * The interaction surface: mouse gestures, block placement, emotes and client-side state.
     *
     * @return this player's interaction facade
     */
    public BotInteraction interaction() {
        if (interaction == null) {
            interaction = new BotInteraction(this);
        }
        return interaction;
    }

    /**
     * The inventory surface: slots, stacks, hotbar rows and the creative menu.
     *
     * @return this player's inventory facade
     */
    public BotInventory inventory() {
        if (inventory == null) {
            inventory = new BotInventory(this);
        }
        return inventory;
    }

    /**
     * The sends for server-opened surfaces: windows and server-defined pages.
     *
     * @return this player's UI facade
     */
    public BotUi ui() {
        if (ui == null) {
            ui = new BotUi(this);
        }
        return ui;
    }

    /**
     * The chat and command sends, including completion requests.
     *
     * @return this player's chat facade
     */
    public BotChat chat() {
        if (chat == null) {
            chat = new BotChat(this);
        }
        return chat;
    }

    /**
     * The connection and session sends: the login stages, the keepalive reply, the disconnect
     * notice and the server-access controls.
     *
     * @return this player's session facade
     */
    public BotSession session() {
        if (session == null) {
            session = new BotSession(this);
        }
        return session;
    }

    /**
     * The world map sends: markers, map teleports and map visibility.
     *
     * @return this player's world map facade
     */
    public BotWorldMap worldMap() {
        if (worldMap == null) {
            worldMap = new BotWorldMap(this);
        }
        return worldMap;
    }

    /**
     * The audio, video and machinima sends.
     *
     * @return this player's media facade
     */
    public BotMedia media() {
        if (media == null) {
            media = new BotMedia(this);
        }
        return media;
    }

    /**
     * The asset editor's to-server surface, sent as this player.
     *
     * @return this player's asset editor facade
     */
    public BotAssetEditor assetEditor() {
        if (assetEditor == null) {
            assetEditor = new BotAssetEditor(this);
        }
        return assetEditor;
    }

    /**
     * The builder tools' to-server surface, sent as this player.
     *
     * @return this player's builder tool facade
     */
    public BotBuilderTool builderTools() {
        if (builderTools == null) {
            builderTools = new BotBuilderTool(this);
        }
        return builderTools;
    }

    /**
     * The trigger volume tool's to-server surface, sent as this player.
     *
     * @return this player's trigger volume facade
     */
    public BotTriggerVolume triggerVolumes() {
        if (triggerVolumes == null) {
            triggerVolumes = new BotTriggerVolume(this);
        }
        return triggerVolumes;
    }

    /**
     * The point tool's to-server surface, sent as this player.
     *
     * @return this player's point tool facade
     */
    public BotPointTool pointTools() {
        if (pointTools == null) {
            pointTools = new BotPointTool(this);
        }
        return pointTools;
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
        gameStream.writeAndFlush(encode(packet)).sync();
    }

    /**
     * Whether this player's connection is still up. False once {@link #close} has run or the server
     * has dropped it — {@link #inbox} keeps everything received before that, so a disconnected
     * player is still worth reading.
     *
     * @return true while the connection is live
     */
    public boolean isConnected() {
        return quicChannel.isActive();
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

    /**
     * Writes without waiting for the flush. The teleport ack is produced while decoding an inbound
     * packet, which runs on the netty event loop — {@code sync()} throws there rather than
     * blocking, so the ack has to leave its write in flight. The future is how the login knows the
     * ack actually went out before it lets a test start moving.
     */
    ChannelFuture sendWithoutWaiting(Packet packet) {
        return gameStream.writeAndFlush(encode(packet));
    }

    private ByteBuf encode(Packet packet) {
        PacketRegistry.PacketInfo info = PacketRegistry.getToServerPacketById(packet.getId());
        if (info == null) {
            throw new IllegalStateException("No to-server packet registered for id " + packet.getId());
        }
        ByteBuf out = Unpooled.buffer();
        PacketIO.writeFramedPacketWithInfo(packet, info, out, UnpooledByteBufAllocator.DEFAULT,
            PacketStatsRecorder.NOOP);
        return out;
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
        WaitOutcome outcome = awaitDrivingTheWorld(() -> inbox.has(type), timeoutMillis);
        if (!outcome.satisfied()) {
            throw new AssertionError("'" + username + "' timed out after " + timeoutMillis
                + "ms waiting for " + type.getSimpleName() + " during login. "
                + outcome.diagnostics() + ", received=" + inbox.names()
                + ", serverMessages=" + inbox.messages() + disconnectReason());
        }
    }

    /**
     * The reason the server gave for hanging up, if it did. Login failures are otherwise reported
     * as a timeout naming only what arrived, which says nothing about why a {@code ServerDisconnect}
     * was among it — and the reason carries a translation key that names the rejection exactly.
     */
    private String disconnectReason() {
        for (ReceivedPacket received : inbox.packets()) {
            if (received.packet() instanceof ServerDisconnect disconnect && disconnect.reason != null) {
                return ", serverHungUpBecause=" + disconnect.reason.messageId
                    + (disconnect.reason.params == null ? "" : " " + disconnect.reason.params);
            }
        }
        return "";
    }

    /**
     * Gives the world-join teleport a chance to arrive and be acked before the caller gets the bot.
     *
     * <p>The server discards a movement packet's position while a teleport ack is outstanding, so a
     * bot handed straight back can send its first move into that gap and watch it vanish. Waiting
     * closes the gap when a teleport is coming.
     *
     * <p>It is best-effort and deliberately does not fail: {@code ClientReady} only queues a
     * teleport while {@code isWaitingForClientReady()} holds, and a join has been observed reaching
     * the world without one ever arriving — a hard wait here failed such a join after sixty seconds.
     * Nothing is owed to the server in that case, because a teleport that was never queued leaves
     * the ack tracker empty and movement unblocked.
     */
    private void awaitJoinTeleport() throws InterruptedException {
        awaitDrivingTheWorld(movement()::joinTeleportAcked, JOIN_TELEPORT_GRACE_MILLIS);
    }

    /** Waits for the join to complete, then reports the readiness a real client reports. */
    private void awaitJoined(long timeoutMillis) throws InterruptedException {
        WaitOutcome outcome = awaitDrivingTheWorld(onServer()::joined, timeoutMillis);
        if (!outcome.satisfied()) {
            throw new AssertionError("Player '" + username + "' did not join within "
                + timeoutMillis + "ms. " + outcome.diagnostics());
        }
        try {
            session().clientReady(true, true);
            // A real client's first movement packet reports idle. Without one the player has no
            // movement state, and other clients render it mid-stride.
            Vector3d at = onServer().positionDrivingTheWorld();
            if (at != null) {
                movement().moveTo(at.x, at.y, at.z);
            }
            // A failed world read throws AssertionError, an Error rather than an Exception, so
            // catching Exception alone would let it past this and out of join() unwrapped.
        } catch (Exception | AssertionError e) {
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
    private WaitOutcome awaitDrivingTheWorld(BooleanSupplier done, long timeoutMillis)
            throws InterruptedException {
        long startNanos = System.nanoTime();
        long deadline = startNanos + timeoutMillis * 1_000_000L;
        TestWorld testWorld = TestServer.get().world();
        World world = testWorld == null ? null : testWorld.raw();
        WorldTicker ticker = testWorld == null ? null : testWorld.ticker();
        long startTick = world == null ? 0 : world.getTick();
        long lastTick = startTick;
        long lastProgressNanos = startNanos;
        int forcedSteps = 0;

        while (!done.getAsBoolean()) {
            if (System.nanoTime() > deadline) {
                return new WaitOutcome(false, stalledAfter(testWorld, startTick, startNanos,
                    forcedSteps));
            }
            if (world != null && ticker != null) {
                long now = world.getTick();
                if (now != lastTick) {
                    lastTick = now;
                    lastProgressNanos = System.nanoTime();
                } else if (System.nanoTime() - lastProgressNanos > 1_000_000_000L) {
                    ticker.stepTicks(40);
                    forcedSteps++;
                    lastProgressNanos = System.nanoTime();
                }
            }
            Thread.sleep(10);
        }
        return new WaitOutcome(true, null);
    }

    /**
     * What a login wait had reached when it gave up.
     *
     * <p>{@code forcedSteps} is the one worth reading first: it counts the times a whole second
     * passed with the tick counter unmoved, so a non-zero value means base ticking had stalled
     * rather than that the wait was merely slow. These failures are rare and have never been
     * reproduced deliberately, so the log line has to be enough on its own.
     */
    private static String stalledAfter(TestWorld world, long startTick, long startNanos,
            int forcedSteps) {
        long elapsedMillis = (System.nanoTime() - startNanos) / 1_000_000L;
        if (world == null) {
            return "[no world; elapsed=" + elapsedMillis + "ms]";
        }
        return "advanced=" + (world.tick() - startTick) + " ticks in " + elapsedMillis
            + "ms, forcedSteps=" + forcedSteps + ", " + WorldSettle.state(world);
    }

    /**
     * Answers the server's keepalive so a long-lived connection is not treated as unresponsive.
     * Best effort: the ping carries no type, so every reply is sent as {@link PongType#Tick}.
     */
    private void replyToPing(Ping ping) {
        try {
            session().pong(ping.id, BotSession.fromProtocol(ping.time), PongKind.TICK, 0);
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
            // The server advertises "hytale/<PROTOCOL_VERSION>" and the version below it, so an
            // outdated client still negotiates and can be told why. Offering the older one is
            // therefore not a compatible fallback: QUICTransport marks anything below
            // ProtocolSettings.PROTOCOL_VERSION for rejection and the bot receives a
            // ServerDisconnect carrying "clientOutdated" before it ever sends Connect. Pinned to
            // the server build like PROTOCOL_CRC, and re-read the same way when Hytale updates.
            .applicationProtocols("hytale/3")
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

    /** Whether a login wait was satisfied, and what the world had reached when it was not. */
    private record WaitOutcome(boolean satisfied, String diagnostics) {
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
            Packet packet;
            try {
                packet = PacketIO.readFramedPacketWithInfo(
                    acc.slice(payloadStart, len), len,
                    UnpooledByteBufAllocator.DEFAULT, info, PacketStatsRecorder.NOOP);
            } catch (Throwable t) {
                inbox.record("<undecodable " + info.name() + ": " + t + ">", null);
                return;
            }
            inbox.record(info.name(), packet);
            try {
                if (packet instanceof Ping ping) {
                    replyToPing(ping);
                } else if (packet instanceof ClientTeleport teleport) {
                    movement().ackTeleport(teleport);
                }
            } catch (Throwable t) {
                // An unacked teleport makes the server ignore every later movement, so the failure
                // is recorded where a test can see it rather than swallowed.
                inbox.record("<reply to " + info.name() + " failed: " + t + ">", null);
            }
        }
    }
}
