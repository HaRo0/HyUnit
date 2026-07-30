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
import com.hypixel.hytale.protocol.Direction;
import com.hypixel.hytale.protocol.MouseButtonEvent;
import com.hypixel.hytale.protocol.MouseButtonState;
import com.hypixel.hytale.protocol.MouseButtonType;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.protocol.PlayerSkin;
import com.hypixel.hytale.protocol.Position;
import com.hypixel.hytale.protocol.Rotation;
import com.hypixel.hytale.protocol.Vector3d;
import com.hypixel.hytale.protocol.WorldInteraction;
import com.hypixel.hytale.protocol.packets.inventory.DropItemStack;
import com.hypixel.hytale.protocol.packets.inventory.MoveItemStack;
import com.hypixel.hytale.protocol.packets.inventory.SetActiveSlot;
import com.hypixel.hytale.protocol.packets.player.ClientMovement;
import com.hypixel.hytale.protocol.packets.player.ClientPlaceBlock;
import com.hypixel.hytale.protocol.packets.player.MouseInteraction;
import com.hypixel.hytale.protocol.packets.setup.RequestAssets;
import com.hypixel.hytale.protocol.packets.setup.SetupFinalize;
import com.hypixel.hytale.protocol.packets.setup.ViewRadius;
import com.hypixel.hytale.server.core.NameMatching;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;
import net.haro0.hytale.hyunit.auth.BotConnections;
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
     * Wall-clock spacing between movement updates, also used to derive a velocity from each step.
     * A real client sends roughly every 16.7ms — once a frame at 60fps, not once a tick — and that
     * rate is what makes movement look continuous rather than stepped.
     */
    private static final double STEP_SECONDS = 1.0 / 60.0;

    /** Blocks per second a real client covers at a normal run. */
    private static final double RUN_SPEED = 5.5;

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
        Connect connect = new Connect();
        connect.protocolCrc = PROTOCOL_CRC;
        connect.protocolBuildNumber = 100;
        connect.clientVersion = "0.5.7";
        connect.clientType = ClientType.Game;
        connect.language = "en_US";
        // Marks this as a simulated player, so the development login is accepted even when the
        // server runs in authenticated mode for a real client. Ignored in insecure mode.
        connect.identityToken = BotConnections.SENTINEL;
        send(connect);

        // Sending ahead of the server's handler transitions is rejected as an unexpected packet.
        awaitPacket(RequestInsecurePlayerOptions.class, 30_000);

        InsecurePlayerOptions options = new InsecurePlayerOptions();
        options.uuid = uuid;
        options.username = username;
        options.skin = skin;
        send(options);

        awaitPacket(ConnectAccept.class, 30_000);

        RequestAssets requestAssets = new RequestAssets();
        requestAssets.assets = new Asset[0];
        send(requestAssets);

        ViewRadius viewRadius = new ViewRadius();
        viewRadius.value = 2;
        send(viewRadius);

        send(new SetupFinalize());

        // ClientReady is unexpected until the server has moved the player into the world, which
        // takes longer when it is reusing an existing player's saved data.
        awaitPacket(JoinWorld.class, 60_000);

        ClientReady ready = new ClientReady();
        ready.readyForChunks = true;
        ready.readyForGameplay = false;
        send(ready);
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
                        sendMovement(at.x, at.y, at.z, yaw, pitch, standingStates());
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
    public TestPlayer move(double x, double y, double z, float yawDegrees, float pitchDegrees)
            throws Exception {
        return sendMovement(x, y, z, yawDegrees, pitchDegrees, standingStates());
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
    public TestPlayer walkTo(double x, double y, double z) throws Exception {
        org.joml.Vector3d from = positionKnown
            ? new org.joml.Vector3d(posX, posY, posZ) : position();
        double distance = from == null ? 0.0 : from.distance(x, y, z);
        int paced = (int) Math.ceil(distance / (RUN_SPEED * STEP_SECONDS));
        return walkTo(x, y, z, Math.max(1, paced));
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
    public TestPlayer walkTo(double x, double y, double z, int steps) throws Exception {
        if (!positionKnown) {
            org.joml.Vector3d current = position();
            if (current == null) {
                throw new IllegalStateException("Cannot walk before " + username + " has a position");
            }
            posX = current.x;
            posY = current.y;
            posZ = current.z;
            positionKnown = true;
        }
        int count = Math.max(1, steps);
        double startX = posX;
        double startY = posY;
        double startZ = posZ;
        // The engine derives yaw from a direction as atan2(-x, -z).
        float heading = (float) Math.toDegrees(Math.atan2(-(x - startX), -(z - startZ)));

        for (int i = 1; i <= count; i++) {
            double fraction = (double) i / count;
            sendMovement(startX + (x - startX) * fraction,
                startY + (y - startY) * fraction,
                startZ + (z - startZ) * fraction,
                heading, 0f, runningStates());
            Thread.sleep(Math.max(1L, Math.round(STEP_SECONDS * 1000)));
        }
        return sendMovement(x, y, z, heading, 0f, standingStates());
    }

    private TestPlayer sendMovement(double x, double y, double z, float yawDegrees,
                                    float pitchDegrees, MovementStates states) throws Exception {
        double dx = positionKnown ? x - posX : 0.0;
        double dy = positionKnown ? y - posY : 0.0;
        double dz = positionKnown ? z - posZ : 0.0;

        // A real client sends an absolute position every update and never populates the relative
        // or wish fields; the server ignores relativePosition when an absolute one is present.
        ClientMovement movement = new ClientMovement();
        movement.absolutePosition = new Position(x, y, z);
        movement.relativePosition = null;
        // Direction is radians on the wire; this API takes degrees.
        float yawRadians = (float) Math.toRadians(yawDegrees);
        float pitchRadians = (float) Math.toRadians(pitchDegrees);
        movement.bodyOrientation = new Direction(yawRadians, pitchRadians, 0f);
        movement.lookOrientation = new Direction(yawRadians, pitchRadians, 0f);
        movement.wishMovement = null;
        movement.velocity = new Vector3d(dx / STEP_SECONDS, dy / STEP_SECONDS, dz / STEP_SECONDS);
        movement.movementStates = states;
        send(movement);

        posX = x;
        posY = y;
        posZ = z;
        yaw = yawDegrees;
        pitch = pitchDegrees;
        positionKnown = true;
        return this;
    }

    private static MovementStates standingStates() {
        MovementStates states = new MovementStates();
        states.idle = true;
        states.horizontalIdle = true;
        states.onGround = true;
        return states;
    }

    /**
     * The state a real client reports while moving normally. It sets {@code running}, not
     * {@code walking} — {@code walking} shows up only in passing, so using it gives a gait the
     * client does not normally render.
     */
    private static MovementStates runningStates() {
        MovementStates states = new MovementStates();
        states.running = true;
        states.onGround = true;
        return states;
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
    public TestPlayer placeBlock(int x, int y, int z, int blockTypeId) throws Exception {
        ClientPlaceBlock place = new ClientPlaceBlock();
        place.position = new BlockPosition(x, y, z);
        place.rotation = new BlockRotation(Rotation.None, Rotation.None, Rotation.None);
        place.placedBlockId = blockTypeId;
        send(place);
        return this;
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
            Pong pong = new Pong();
            pong.id = ping.id;
            pong.time = ping.time;
            pong.type = PongType.Tick;
            pong.packetQueueSize = 0;
            send(pong);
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
