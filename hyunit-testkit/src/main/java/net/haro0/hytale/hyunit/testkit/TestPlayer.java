package net.haro0.hytale.hyunit.testkit;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.protocol.FormattedMessage;
import com.hypixel.hytale.protocol.MouseButtonState;
import com.hypixel.hytale.protocol.MouseButtonType;
import com.hypixel.hytale.protocol.MovementStates;
import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.PacketRegistry;
import com.hypixel.hytale.protocol.PlayerSkin;
import com.hypixel.hytale.protocol.io.PacketIO;
import com.hypixel.hytale.protocol.io.PacketStatsRecorder;
import com.hypixel.hytale.protocol.packets.auth.ConnectAccept;
import com.hypixel.hytale.protocol.packets.connection.Ping;
import com.hypixel.hytale.protocol.packets.connection.PongType;
import com.hypixel.hytale.protocol.packets.connection.RequestInsecurePlayerOptions;
import com.hypixel.hytale.protocol.packets.interface_.ServerMessage;
import com.hypixel.hytale.protocol.packets.inventory.DropItemStack;
import com.hypixel.hytale.protocol.packets.inventory.MoveItemStack;
import com.hypixel.hytale.protocol.packets.inventory.SetActiveSlot;
import com.hypixel.hytale.protocol.packets.player.ClientMovement;
import com.hypixel.hytale.protocol.packets.player.JoinWorld;
import com.hypixel.hytale.protocol.packets.player.MouseInteraction;
import com.hypixel.hytale.protocol.packets.window.SelectSlotAction;
import com.hypixel.hytale.protocol.packets.window.SendWindowAction;
import com.hypixel.hytale.server.core.NameMatching;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.WorldTicker;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import net.haro0.hytale.hyunit.testkit.internal.JumpStep;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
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
 *
 * <p>What lives here is lifecycle, identity and intent. The raw typed sends are grouped behind
 * facades — {@link #movement()}, {@link #interaction()}, {@link #inventory()}, {@link #ui()},
 * {@link #chat()}, {@link #session()}, {@link #worldMap()} and {@link #media()} for core play,
 * {@link #assetEditor()}, {@link #builderTools()} and {@link #triggerVolumes()} for the in-game
 * tooling. Every one of them returns this player, so a facade hop never breaks a chain.
 *
 * <p>The semantic actions — {@code moveForward}, {@code jump}, {@code attack}, {@code drop} and the
 * rest — stay flat on this class. They express intent in world units, several of them cut across
 * more than one facade, and they read as a sentence:
 * {@code player.moveForward(5).strafe(-2).jump()}.
 */
public final class TestPlayer implements AutoCloseable {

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

    private static final int MAX_DECODED_PAYLOAD = 64 * 1024;

    private final String username;
    private final UUID uuid;
    private final NioEventLoopGroup group;
    private final Channel udpChannel;
    private final QuicChannel quicChannel;
    private final List<String> inbound = Collections.synchronizedList(new ArrayList<>());
    private final List<String> messages = Collections.synchronizedList(new ArrayList<>());
    private final List<Packet> decoded = Collections.synchronizedList(new ArrayList<>());

    PlayerSkin skin;

    private QuicStreamChannel gameStream;

    // Movement packets carry an absolute position, so the last one sent has to be remembered for
    // lookAt() to turn in place rather than teleport to the origin.
    volatile double posX;
    volatile double posY;
    volatile double posZ;
    volatile float yaw;
    volatile float pitch;
    volatile boolean positionKnown;
    volatile int activeSlot;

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
     * The movement sends: absolute moves, turning in place, walking a path, and riding.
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
     * The interaction sends: mouse gestures, block placement, emotes and client-side state.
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
     * The inventory sends: slots, stacks, hotbar rows and the creative menu.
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
        for (JumpStep step : MovementSimulator.jumpArc()) {
            sendMovement(posX, groundY + step.heightAboveGround(), posZ, yaw, pitch, step.states());
            Thread.sleep(Math.max(1L, Math.round(MovementSimulator.STEP_SECONDS * 1000)));
        }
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
        interaction().click(MouseButtonType.Left, MouseButtonState.Pressed, null);
        return interaction().click(MouseButtonType.Left, MouseButtonState.Released, null);
    }

    /**
     * Right-clicks with nothing named, the gesture for using whatever the player is pointing at.
     * Use {@link InteractionSends#useBlock} instead when the target block is known.
     *
     * @return this player
     * @throws Exception if a write fails
     */
    @SemanticAction
    @Sends(MouseInteraction.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer interact() throws Exception {
        interaction().click(MouseButtonType.Right, MouseButtonState.Pressed, null);
        return interaction().click(MouseButtonType.Right, MouseButtonState.Released, null);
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
        interaction().click(MouseButtonType.Right, MouseButtonState.Pressed, itemId);
        return interaction().click(MouseButtonType.Right, MouseButtonState.Released, itemId);
    }

    /**
     * Selects a hotbar slot.
     *
     * <p>Carries the same warning as {@link InventorySends#selectSlot}: on its own, without an
     * interaction to justify it, the server disconnects the player. {@link #activeSlot(int)} is
     * what most tests want.
     *
     * @param slot slot index within the hotbar
     * @return this player
     * @throws Exception if the write fails
     */
    @SemanticAction
    @Sends(SetActiveSlot.class)
    @Uncalibrated(area = "inventory")
    public TestPlayer selectHotbarSlot(int slot) throws Exception {
        return inventory().selectSlot(HOTBAR_SECTION, slot);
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
        return inventory().moveItem(inventorySectionId, fromSlot, quantity, inventorySectionId,
            toSlot);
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
        return inventory().dropItem(HOTBAR_SECTION, slot, quantity);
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
        return ui().sendWindowAction(windowId, select);
    }

    /**
     * Sets the slot that subsequent interactions report as active, without sending a packet.
     *
     * <p>This is the safe way to change the active slot. The server rejects a bare
     * {@link InventorySends#selectSlot} with "Attempted to change the hotbar slot without an
     * interaction" and disconnects, because a real client only changes slots as part of an
     * interaction.
     *
     * @param slot slot index
     * @return this player
     */
    public TestPlayer activeSlot(int slot) {
        activeSlot = slot;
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

    /** Names of every packet the server has sent, in order. */
    public List<String> inboundPacketNames() {
        return List.copyOf(inbound);
    }

    /** Text of every {@code ServerMessage} the server has sent, including command replies. */
    public List<String> serverMessages() {
        return List.copyOf(messages);
    }

    /**
     * Every decoded packet the server has sent, in order, for assertions on specific types.
     *
     * <p>Payloads larger than 64 KiB are not decoded — the asset stream sent during login runs to
     * hundreds of kilobytes per packet. Those still appear in {@link #inboundPacketNames()}.
     *
     * @return decoded inbound packets
     */
    public List<Packet> receivedPackets() {
        return List.copyOf(decoded);
    }

    /**
     * The decoded packets of one type the server has sent.
     *
     * @param <T> packet type
     * @param type packet class to filter by
     * @return matching packets, in order
     */
    public <T extends Packet> List<T> receivedPackets(Class<T> type) {
        List<T> matches = new ArrayList<>();
        for (Packet packet : receivedPackets()) {
            if (type.isInstance(packet)) {
                matches.add(type.cast(packet));
            }
        }
        return matches;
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
     * Writes one movement update and remembers where it left the player, which is what lets a later
     * orientation-only send turn in place.
     */
    TestPlayer sendMovement(double x, double y, double z, float yawDegrees,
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
     * Spreads a move over {@code steps} updates in the given movement state, facing the direction
     * of travel and settling to standing at the destination.
     */
    TestPlayer travelTo(double x, double y, double z, int steps, MovementStates states)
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

    /** Flattens a server message into its translation ids and literal text. */
    private static String render(FormattedMessage message) {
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
            for (FormattedMessage child : message.children) {
                sb.append(render(child));
            }
        }
        return sb.toString();
    }

    private void login() throws Exception {
        session().sendConnect();

        // Sending ahead of the server's handler transitions is rejected as an unexpected packet.
        awaitPacket(RequestInsecurePlayerOptions.class, 30_000);

        session().sendPlayerOptions();

        awaitPacket(ConnectAccept.class, 30_000);

        session().requestAssets();
        session().viewRadius(2);
        session().setupFinalize();

        // ClientReady is unexpected until the server has moved the player into the world, which
        // takes longer when it is reusing an existing player's saved data.
        awaitPacket(JoinWorld.class, 60_000);

        session().clientReady(true, false);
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
                try {
                    session().clientReady(true, true);
                    // A real client's first movement packet reports idle. Without one the player
                    // has no movement state, and other clients render it mid-stride.
                    Vector3d at = position();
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

    /** Travels {@code blocks} along {@code heading} at the given pace, in that movement state. */
    private TestPlayer travel(float heading, double blocks, double blocksPerSecond,
                              MovementStates states) throws Exception {
        requirePosition("move");
        double[] offset = MovementSimulator.forwardOffset(heading, blocks);
        return travelTo(posX + offset[0], posY, posZ + offset[1],
            MovementSimulator.stepsFor(Math.abs(blocks), blocksPerSecond), states);
    }

    /**
     * Adopts the entity's position as the last one sent, so a relative action has something to work
     * from. Throws when the player has no entity yet.
     */
    private void requirePosition(String action) {
        if (positionKnown) {
            return;
        }
        Vector3d current = position();
        if (current == null) {
            throw new IllegalStateException("Cannot " + action + " before " + username
                + " has a position");
        }
        posX = current.x;
        posY = current.y;
        posZ = current.z;
        positionKnown = true;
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
                        if (packet instanceof ServerMessage message) {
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
