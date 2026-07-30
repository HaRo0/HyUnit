package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.PacketRegistry;
import com.hypixel.hytale.protocol.io.PacketIO;
import com.hypixel.hytale.protocol.io.PacketStatsRecorder;
import com.hypixel.hytale.protocol.packets.connection.ClientType;
import com.hypixel.hytale.protocol.packets.connection.Connect;
import com.hypixel.hytale.protocol.packets.connection.InsecurePlayerOptions;
import com.hypixel.hytale.protocol.packets.interface_.ChatMessage;
import com.hypixel.hytale.protocol.packets.player.ClientReady;
import com.hypixel.hytale.protocol.Asset;
import com.hypixel.hytale.protocol.packets.setup.RequestAssets;
import com.hypixel.hytale.protocol.packets.setup.SetupFinalize;
import com.hypixel.hytale.protocol.packets.setup.ViewRadius;
import com.hypixel.hytale.server.core.NameMatching;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;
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
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * A simulated player that connects to the in-process test server over QUIC and
 * completes the insecure/development login, so tests can exercise code paths that
 * require a real player — commands, inventories, interactions.
 *
 * <p>Everything needed is on the Hytale server jar: it bundles Netty's QUIC codec,
 * BoringSSL and the platform natives, so there is no extra dependency.
 */
public final class HytaleTestClient implements AutoCloseable {

    /**
     * The server rejects any {@code Connect} whose CRC does not match this. The value is
     * a literal in {@code InitialPacketHandler.handle(Connect)} with no referenceable
     * symbol, so it is pinned to the server build and must be re-read when Hytale updates.
     */
    private static final int PROTOCOL_CRC = 1316766548;

    private final String username;
    private final UUID uuid;
    private final NioEventLoopGroup group;
    private final Channel udpChannel;
    private final QuicChannel quicChannel;
    private QuicStreamChannel gameStream;

    private HytaleTestClient(String username, UUID uuid, NioEventLoopGroup group,
                             Channel udpChannel, QuicChannel quicChannel) {
        this.username = username;
        this.uuid = uuid;
        this.group = group;
        this.udpChannel = udpChannel;
        this.quicChannel = quicChannel;
    }

    /**
     * Connects a player and blocks until the server reports it joined a world.
     *
     * @throws AssertionError if the login does not complete within {@code timeoutMillis}
     */
    public static HytaleTestClient join(String username, long timeoutMillis) throws Exception {
        HytaleTestClient client = connect(username);
        try {
            client.login();
            client.awaitJoined(timeoutMillis);
            return client;
        } catch (Throwable t) {
            client.close();
            throw t;
        }
    }

    public static HytaleTestClient join(String username) throws Exception {
        return join(username, 60_000);
    }

    private static HytaleTestClient connect(String username) throws Exception {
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
            .remoteAddress(new InetSocketAddress("127.0.0.1", HytaleServerHarness.serverPort()))
            .connect().get(20, TimeUnit.SECONDS);

        HytaleTestClient client =
            new HytaleTestClient(username, UUID.randomUUID(), group, udp, quic);
        client.gameStream = quic
            .createStream(QuicStreamType.BIDIRECTIONAL, client.new Recorder())
            .sync().getNow();
        return client;
    }

    private void login() throws Exception {
        Connect connect = new Connect();
        connect.protocolCrc = PROTOCOL_CRC;
        connect.protocolBuildNumber = 100;
        connect.clientVersion = "0.5.7";
        connect.clientType = ClientType.Game;
        connect.language = "en_US";
        send(connect);

        InsecurePlayerOptions options = new InsecurePlayerOptions();
        options.uuid = uuid;
        options.username = username;
        options.skin = null;
        send(options);

        RequestAssets requestAssets = new RequestAssets();
        requestAssets.assets = new Asset[0];
        send(requestAssets);

        ViewRadius viewRadius = new ViewRadius();
        viewRadius.value = 2;
        send(viewRadius);

        send(new SetupFinalize());

        ClientReady ready = new ClientReady();
        ready.readyForChunks = true;
        ready.readyForGameplay = false;
        send(ready);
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
        World world = HytaleServerHarness.defaultWorld();
        WorldTicker ticker = world == null ? null : HytaleServerHarness.ticker(world);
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
    public void chat(String message) throws Exception {
        send(new ChatMessage(message));
    }

    /**
     * Grants permission nodes to this player. Without this, commands are refused with
     * {@code server.commands.parsing.error.noPermissionForCommand} — a freshly connected
     * player has no permissions at all.
     */
    public HytaleTestClient grantPermissions(String... nodes) {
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

    private void send(Packet packet) throws Exception {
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
                if (info != null
                        && id == com.hypixel.hytale.protocol.packets.interface_.ServerMessage.PACKET_ID) {
                    try {
                        Packet decoded = PacketIO.readFramedPacketWithInfo(
                            acc.slice(payloadStart, len), len,
                            UnpooledByteBufAllocator.DEFAULT, info, PacketStatsRecorder.NOOP);
                        var serverMessage =
                            (com.hypixel.hytale.protocol.packets.interface_.ServerMessage) decoded;
                        messages.add(render(serverMessage.message));
                    } catch (Throwable t) {
                        messages.add("<undecodable ServerMessage: " + t + ">");
                    }
                }
                acc.readerIndex(payloadStart);
                acc.skipBytes(len);
            }
            acc.discardReadBytes();
        }
    }
}
