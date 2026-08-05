package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.NameMatching;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import net.haro0.hytale.hyunit.testkit.TestServer;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.joml.Vector3d;

import java.time.Duration;
import java.util.Arrays;
import java.util.HashSet;

/**
 * What the server holds for this player, reached from {@link TestPlayer#onServer()} and read
 * without the protocol.
 *
 * <p>The third of the three relationships a test has with the server, and the one that skips the
 * wire entirely: {@code Bot*} is what the bot sends, {@link Inbox} is what the server sends the
 * bot, and this is what the server holds regardless of either. Nothing here is a packet, so nothing
 * here can be rejected, validated or delayed — these read the entity store and the universe in
 * process, on the world thread where that is required.
 *
 * <p>That difference is the point of the split. {@code player.movement().moveTo(x, y, z)} asks the
 * server to move the bot and the server may decline; {@code player.onServer().position()} reports
 * where the bot actually is. Assert on this one.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class PlayerOnServer {

    // The assertion layer's own default (PlayerCheck, WorldCheck). Deliberately not a parameter:
    // a reader that cannot advance time has one honest budget, and a knob would be published
    // surface for something nothing has needed.
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(5);

    private final TestPlayer player;

    /**
     * Whether the player's entity is live in the world.
     *
     * <p>Deliberately not {@code Universe.getPlayerCount()} — the universe registers the player
     * before the world-thread work that inserts the entity, so the count rises while the entity is
     * still absent. This is the server's answer, not the connection's: it says nothing about
     * whether the QUIC channel is open or the login finished.
     *
     * @return true once the entity exists and its reference is valid
     */
    public boolean joined() {
        PlayerRef ref = playerRef();
        return ref != null && ref.getReference() != null && ref.getReference().isValid();
    }

    /**
     * The universe's record of this player.
     *
     * @return the reference, or null if the universe does not know the name yet
     */
    public PlayerRef playerRef() {
        Universe universe = Universe.get();
        return universe == null
            ? null
            : universe.getPlayerByUsername(player.username(), NameMatching.EXACT);
    }

    /**
     * A live component of this player's entity, read on the world thread
     * <strong>without advancing time</strong>.
     *
     * <p>Waits up to five seconds for a tick something else produces, the same budget the assertion
     * layer allows itself. On a frozen world with no pending steps nothing drains the read, so this
     * throws rather than quietly stepping the world to satisfy itself — a reader that advanced the
     * clock would change the very thing it was asked to report.
     *
     * <p>To read a frozen world, step it first with {@code world.step(n)}, or assert through
     * {@code assertOnServer(player)}, whose {@code .stepping(n)} buys a bounded number of ticks for
     * exactly this. {@code .stepping} is not available here: it belongs to an assertion chain, not
     * to a reader.
     *
     * @param <T> component type
     * @param type the component type to fetch
     * @return the component, or null if the player has no entity or no such component
     * @throws AssertionError if no tick drains the read within five seconds
     */
    public <T extends Component<EntityStore>> T component(ComponentType<EntityStore, T> type) {
        return TestServer.get().world().call(() -> lookUp(type), READ_TIMEOUT);
    }

    /**
     * Where the server has this player, which is not necessarily where the bot last said it was.
     *
     * <p>Does not advance time, and throws on a frozen world for the reasons given on
     * {@link #component}.
     *
     * @return a copy of the entity's position, or null if it has no entity yet
     * @throws AssertionError if no tick drains the read within five seconds
     */
    public Vector3d position() {
        return copyOf(component(TransformComponent.getComponentType()));
    }

    /**
     * Grants permission nodes to this player, writing them straight into the server's permission
     * provider. Without this, commands are refused with
     * {@code server.commands.parsing.error.noPermissionForCommand} — a freshly connected player has
     * no permissions at all.
     *
     * @param nodes the permission nodes to grant
     * @return this player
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
        provider.addUserPermissions(player.uuid(), new HashSet<>(Arrays.asList(nodes)));
        return player;
    }

    /**
     * Where the server has this player, read by <strong>driving the world</strong> until the read
     * drains rather than waiting for a tick something else produces.
     *
     * <p>Not published, and not a second spelling of {@link #position()} for callers to choose
     * between. It exists for the two places inside the testkit that are entitled to advance time —
     * the login, which has to survive whatever a test did to the world, and movement, which is
     * asking the world to change anyway. Everything a test writes reads {@link #position()}, which
     * does not advance time and says so.
     */
    Vector3d positionDrivingTheWorld() {
        return copyOf(TestServer.get().world()
            .callDrivingTheWorld(() -> lookUp(TransformComponent.getComponentType())));
    }

    private <T extends Component<EntityStore>> T lookUp(ComponentType<EntityStore, T> type) {
        PlayerRef ref = playerRef();
        if (ref == null) {
            return null;
        }
        var reference = ref.getReference();
        if (reference == null || !reference.isValid()) {
            return null;
        }
        return reference.getStore().getComponent(reference, type);
    }

    private static Vector3d copyOf(TransformComponent transform) {
        return transform == null ? null : new Vector3d(transform.getPosition());
    }
}
