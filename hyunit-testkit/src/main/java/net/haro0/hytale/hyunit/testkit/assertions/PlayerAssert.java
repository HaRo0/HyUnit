package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.assetstore.map.AssetMapWithIndexes;
import com.hypixel.hytale.builtin.weather.WeatherPlugin;
import com.hypixel.hytale.builtin.weather.components.WeatherTracker;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.weather.config.Weather;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.DisplayNameComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entitystats.asset.EntityStatType;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.permissions.provider.PermissionProvider;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.units.GameMode;

import java.time.Duration;
import java.util.Set;

/**
 * Assertions about what the server holds for one player, reached from
 * {@link HyUnitAssertions#assertOnServer(TestPlayer)}.
 *
 * <p>Server truth, not bot belief. What a simulated player sent is a request the server may
 * decline, so a test that asserts on its own send has proved nothing; these read what the server
 * actually did with it.
 *
 * <p>Nothing here advances time, and the player's reads fall into two kinds:
 *
 * <ul>
 *   <li>{@link #position()}, {@link #inventory()} and {@link #component} read the entity store,
 *       which is only readable from inside a tick. On a frozen world nothing drains that read, so
 *       {@link #stepping} is what makes them answerable at all.</li>
 *   <li>{@link #joined()}, {@link #notJoined()}, {@link #hasPermission} and
 *       {@link #lacksPermission} read a player reference, the universe and the permission
 *       provider. None needs a tick, so they are unaffected by a freeze and a tick budget buys
 *       them nothing. Inserting the entity <em>is</em> world-thread work, but
 *       {@code TestServer.join} blocks until it has happened and is the only way to obtain a
 *       player, so there is no reachable state where ticks would move any of these.</li>
 * </ul>
 *
 * <p>Waiting depends on what is being asserted, and each terminal declares which it is rather than
 * having it inferred: positive assertions poll until they hold or the timeout expires, five seconds
 * by default, while negative ones — absence, non-change, inequality — are evaluated exactly once
 * and never waited on.
 *
 * <p>{@link #stepping}, {@link #within} and {@link #after} configure the whole chain, so they are
 * only valid before a subject is chosen. The last call of each wins.
 */
public final class PlayerAssert {

    private final TestPlayer player;
    private final PlayerCheck check;

    PlayerAssert(TestPlayer player) {
        this.player = player;
        this.check = new PlayerCheck(player, this::state);
    }

    /**
     * Buys up to {@code maxTicks} manual ticks for this assertion, so that a frozen world can still
     * be observed and can still reach the state being waited for.
     *
     * <p>Applies to the store-backed reads only — a position, an inventory or a component. The
     * others do not queue anything onto the world thread, so there is nothing for a tick to
     * drain, and nothing they report can be moved by one either.
     *
     * <p>One tick is driven at a time and the observation is queued before each, so the ticks an
     * assertion consumes are a function of the test rather than of the scheduler. At most
     * {@code maxTicks + 1} are driven: the caller buys {@code maxTicks}, and one more is issued to
     * drain the observation of the last of them, which is otherwise unobservable.
     *
     * <p>Only legal on a frozen world. On a running one, seizing manual control would compress over
     * a second of game time into a handful of ticks, which is the very thing this layer refuses to
     * do.
     *
     * @param maxTicks how many ticks may be driven, which must be positive
     * @return this
     * @throws IllegalStateException if the world is not frozen, or the caller is the world thread
     */
    public PlayerAssert stepping(int maxTicks) {
        check.stepping(maxTicks);
        return this;
    }

    /**
     * Polls for up to {@code timeout} instead of the default five seconds.
     *
     * <p>Rejected by negative assertions, which take one snapshot and would pass trivially however
     * long the caller was willing to wait. Use {@link #after} to settle first.
     *
     * @param timeout how long a positive assertion may keep polling
     * @return this
     */
    public PlayerAssert within(Duration timeout) {
        check.within(timeout);
        return this;
    }

    /**
     * Waits {@code settle} and then looks exactly once, whatever the assertion's polarity.
     *
     * <p>This is how an absence is asserted after a settling period: {@code .within} polls until
     * something becomes true, this one lets the server get on with it and then reports what it
     * found.
     *
     * @param settle how long to wait before looking
     * @return this
     */
    public PlayerAssert after(Duration settle) {
        check.after(settle);
        return this;
    }

    /**
     * Narrows to where the server has this player, which is not necessarily where the bot last said
     * it was.
     *
     * @return assertions about that position
     */
    public PositionAssert position() {
        check.subjectChosen();
        return new PositionAssert(check);
    }

    /**
     * Asserts the player's entity is live in the world, waiting for it to become so.
     *
     * <p>The server's answer, not the connection's: it says nothing about whether the QUIC channel
     * is open or the login finished.
     *
     * @return this
     */
    public PlayerAssert joined() {
        check.subjectChosen();
        check.expect(this::isJoined, joined -> joined,
            "Expected '" + player.username() + "' to have joined the world.",
            joined -> "The server has no live entity for them.");
        return this;
    }

    /**
     * Asserts the player's entity is not in the world, evaluated once and never waited on.
     *
     * @return this
     */
    public PlayerAssert notJoined() {
        check.subjectChosen();
        check.expectOnce(".notJoined()", this::isJoined, joined -> !joined,
            "Expected '" + player.username() + "' not to be in the world.",
            joined -> "The server has a live entity for them.");
        return this;
    }

    /**
     * Narrows to what the server has in this player's inventory.
     *
     * @return assertions about it
     */
    public InventoryAssert inventory() {
        check.subjectChosen();
        return new InventoryAssert(check);
    }

    /**
     * Asserts the server grants this player a permission node, waiting for it to be granted.
     *
     * <p>Permissions are keyed by uuid rather than by connection, so this reads the same answer for
     * a player that has since disconnected.
     *
     * @param node the permission node, as {@code grantPermissions} spells it
     * @return this
     */
    public PlayerAssert hasPermission(String node) {
        check.subjectChosen();
        requireNode(node);
        check.expect(this::permissions, held -> held.contains(node),
            "Expected '" + player.username() + "' to have the permission '" + node + "'.",
            PlayerAssert::describe);
        return this;
    }

    /**
     * Asserts the server grants this player no such permission node, evaluated once and never
     * waited on.
     *
     * @param node the permission node this player must not have
     * @return this
     */
    public PlayerAssert lacksPermission(String node) {
        check.subjectChosen();
        requireNode(node);
        check.expectOnce(".lacksPermission()", this::permissions, held -> !held.contains(node),
            "Expected '" + player.username() + "' not to have the permission '" + node + "'.",
            PlayerAssert::describe);
        return this;
    }

    /**
     * Asserts the weather this player was <strong>told</strong> about, waiting for it to arrive.
     *
     * <p>The only weather terminal that tests the wire rather than the world. The other three read
     * what the server holds — {@code assertOnServer(world).weatherAt(...)} reports what the sky is
     * doing at a place, {@code weatherIsForcedTo(...)} whether something overrode it — while this
     * one reports the last weather the server actually pushed to this client. They can disagree, and
     * where they do the disagreement is the bug: a player standing in rain who was never sent rain
     * sees a clear sky.
     *
     * <p>Reads {@code WeatherTracker}, which the server updates about once a second and only when
     * the value changes, so this waits rather than snapping.
     *
     * @param weatherId the weather asset's name
     * @return this
     */
    public PlayerAssert weatherIs(String weatherId) {
        check.subjectChosen();
        // expectInStore, not expect: the tracker is a component, and componentOf only works from
        // inside an observation that is already on the world thread.
        check.expectInStore(this::weatherTold, told -> told != null && told.equals(weatherId),
            "Expected '" + player.username() + "' to have been told the weather is " + weatherId
                + ".",
            told -> told == null ? "It has not been told any weather yet." : "It was told " + told
                + ".");
        return this;
    }

    /**
     * Narrows to one of this player's stats — {@code Health}, {@code Oxygen}, {@code Stamina},
     * {@code Mana}, {@code SignatureEnergy} and {@code Ammo} are the ones the engine ships, and a
     * mod may add more.
     *
     * <p>The name is resolved to its index here and checked here, so a misspelling fails naming the
     * name rather than reporting that the player has no such stat.
     *
     * @param name the stat asset's name
     * @return assertions about that stat
     */
    public StatAssert stat(String name) {
        check.subjectChosen();
        return new StatAssert(check, name, statIndex(name));
    }

    /**
     * Asserts the server has this player in a game mode, waiting for it to be switched.
     *
     * @param mode the game mode they must be in
     * @return this
     */
    public PlayerAssert isInGameMode(GameMode mode) {
        if (mode == null) {
            throw new IllegalArgumentException("mode is null");
        }
        check.subjectChosen();
        check.expectInStore(this::gameMode,
            held -> held != null && held.getValue() == mode.wireValue(),
            "Expected '" + player.username() + "' to be in " + mode + " mode.",
            held -> held == null
                ? "The server holds no player component for them."
                : "They are in " + held.name() + " mode.");
        return this;
    }

    /**
     * Asserts the player is dead, waiting for them to die.
     *
     * <p>Death is a component the server adds when the player dies and removes when they respawn,
     * so this is the server's own answer rather than a stat read that could race a respawn.
     *
     * @return this
     */
    public PlayerAssert isDead() {
        check.subjectChosen();
        check.expectInStore(this::death, death -> death != null,
            "Expected '" + player.username() + "' to be dead.",
            death -> "They are alive.");
        return this;
    }

    /**
     * Asserts the player is not dead, evaluated once and never waited on.
     *
     * @return this
     */
    public PlayerAssert isAlive() {
        check.subjectChosen();
        check.expectInStoreOnce(".isAlive()", this::death, death -> death == null,
            "Expected '" + player.username() + "' to be alive.",
            death -> "They are dead, of " + causeOf(death) + ".");
        return this;
    }

    /**
     * Asserts the player died of a particular cause, waiting for them to die of it.
     *
     * @param cause the damage cause asset's name, such as {@code Fall} or {@code Drowning}
     * @return this
     */
    public PlayerAssert diedOf(String cause) {
        check.subjectChosen();
        requireCause(cause);
        check.expectInStore(this::death,
            death -> death != null && cause.equalsIgnoreCase(causeOf(death)),
            "Expected '" + player.username() + "' to have died of " + cause + ".",
            death -> death == null ? "They are alive." : "They died of " + causeOf(death) + ".");
        return this;
    }

    /**
     * Asserts the name the server displays for this player, waiting for it to be set.
     *
     * <p>Compares the message's flattened text — its id, its raw text and its children joined in
     * order — so a name assembled from parts reads as the whole a player sees.
     *
     * @param text the display name they must carry
     * @return this
     */
    public PlayerAssert displayNameIs(String text) {
        if (text == null) {
            throw new IllegalArgumentException("text is null");
        }
        check.subjectChosen();
        check.expectInStore(this::displayName, shown -> text.equals(shown),
            "Expected '" + player.username() + "' to be displayed as '" + text + "'.",
            shown -> shown == null
                ? "The server displays no name for them."
                : "It displays '" + shown + "'.");
        return this;
    }

    /**
     * Narrows to one component of this player's entity.
     *
     * @param <T> the component type
     * @param type the component type to read
     * @return assertions about that component
     */
    public <T extends Component<EntityStore>> PlayerComponentAssert<T> component(
        ComponentType<EntityStore, T> type) {
        if (type == null) {
            throw new IllegalArgumentException("type is null");
        }
        check.subjectChosen();
        return new PlayerComponentAssert<>(check, type);
    }

    private Boolean isJoined() {
        return player.onServer().joined();
    }

    /**
     * The last weather this player's client was sent, or null before it has been sent any.
     *
     * <p>Reaches the entity through {@code componentOf}, which is on the world thread already —
     * never through {@code PlayerOnServer.component}, whose own timeout would stack on this check's.
     */
    private String weatherTold() {
        if (WeatherPlugin.get() == null) {
            throw new AssertionError("The Weather builtin is not loaded, so nothing has told this"
                + " player any weather and there is nothing to assert.");
        }
        WeatherTracker tracker = check.componentOf(WeatherTracker.getComponentType());
        if (tracker == null) {
            return null;
        }
        int index = tracker.getWeatherIndex();
        if (index == Weather.UNKNOWN_ID) {
            return null;
        }
        var asset = Weather.getAssetMap().getAsset(index);
        return asset == null ? null : asset.getId();
    }

    /** The server's game mode for this player, or null before it holds a player component. */
    private com.hypixel.hytale.protocol.GameMode gameMode() {
        Player component = check.componentOf(Player.getComponentType());
        return component == null ? null : component.getGameMode();
    }

    /** The player's death, or null while they are alive. */
    private DeathComponent death() {
        return check.componentOf(DeathComponent.getComponentType());
    }

    /** The name the server displays, flattened, or null before one is set. */
    private String displayName() {
        DisplayNameComponent component = check.componentOf(DisplayNameComponent.getComponentType());
        return component == null ? null : flatten(component.getDisplayName());
    }

    private Set<String> permissions() {
        PermissionsModule module = PermissionsModule.get();
        if (module == null) {
            throw new IllegalStateException("PermissionsModule is not loaded");
        }
        PermissionProvider provider = module.getFirstPermissionProvider();
        if (provider == null) {
            throw new IllegalStateException("no PermissionProvider is registered");
        }
        // getUserPermissions wraps the provider's own live set and releases its lock before
        // returning, so anything held past this line would change underneath the assertion.
        return Set.copyOf(provider.getUserPermissions(player.uuid()));
    }

    private String state() {
        return "[player '" + player.username() + "' connected=" + player.isConnected()
            + ", joined=" + player.onServer().joined() + "]";
    }

    private static void requireNode(String node) {
        if (node == null || node.isBlank()) {
            throw new IllegalArgumentException("A permission node cannot be blank.");
        }
    }

    /**
     * The index of a stat asset, refusing a name this server has never heard of.
     *
     * <p>Resolved through the asset map's index for the same reason block names are: an unresolved
     * name would otherwise compare unequal to every value and the failure would read as "the stat
     * is wrong" rather than "there is no such stat".
     */
    private static int statIndex(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A stat name cannot be blank.");
        }
        int index = EntityStatType.getAssetMap().getIndex(name);
        if (index == AssetMapWithIndexes.NOT_FOUND) {
            throw new IllegalArgumentException("This server has no stat named '" + name + "'.");
        }
        return index;
    }

    private static void requireCause(String cause) {
        if (cause == null || cause.isBlank()) {
            throw new IllegalArgumentException("A damage cause cannot be blank.");
        }
        if (DamageCause.getAssetMap().getIndex(cause) == AssetMapWithIndexes.NOT_FOUND) {
            throw new IllegalArgumentException("This server has no damage cause named '" + cause
                + "'.");
        }
    }

    private static String causeOf(DeathComponent death) {
        DamageCause cause = death == null ? null : death.getDeathCause();
        return cause == null ? "no recorded cause" : cause.getId();
    }

    /** A message as the player reads it: its id, its text and its children, in order. */
    private static String flatten(Message message) {
        if (message == null) {
            return null;
        }
        StringBuilder text = new StringBuilder();
        if (message.getMessageId() != null) {
            text.append(message.getMessageId());
        }
        if (message.getRawText() != null) {
            text.append(message.getRawText());
        }
        if (message.getChildren() != null) {
            for (Message child : message.getChildren()) {
                text.append(flatten(child));
            }
        }
        return text.toString();
    }

    private static String describe(Set<String> held) {
        return held.isEmpty() ? "They have no permissions at all." : "They have " + held + ".";
    }
}
