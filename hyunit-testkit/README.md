# hyunit-testkit

The machinery: boot a server, control the world, connect simulated players. **No test-framework
dependency** — deliberately, so runners other than JUnit can use it.

## Packages

| Package | Holds |
|---|---|
| `net.haro0.hytale.hyunit.testkit` | `TestServer`, the agent entry point, and the `@Sends`, `@SemanticAction` and `@Uncalibrated` markers |
| `...testkit.world` | `TestWorld` |
| `...testkit.player` | `TestPlayer`, all twelve `Bot*` facades, `Inbox`/`ReceivedPacket`, `PlayerOnServer` |
| `...testkit.assertions` | `HyUnitAssertions` and the fluent assertion types it returns |
| `...testkit.internal` | movement simulation and the assertion layer's waiter; not published surface, excluded from javadoc |

The player's facades share a package with `TestPlayer` rather than sitting under it, because they
reach state it does not publish — the slot interactions report as active, the skin the login sends.

## Booting

Launch the JVM with `-javaagent:hyunit-testkit.jar`, which the jar's `Premain-Class` supports, then:

```java
TestServer server = TestServer.boot();
```

`boot()` calls `LateMain.lateMain(...)`, bypassing the early-plugin classloader because the agent
has already done the transforming. **One server per JVM**, shared by everything in it.

There is no way to install the transform from code. It adds a field to `World`, and a class the JVM
has already defined cannot gain one, so the only reliable moment is `premain` — before any
application class loads. `boot()` calls `requireAgent()` first, which fails with the argument to add
rather than letting the run break later somewhere confusing.

## TestWorld

`freeze()`, `step(n)`, `stepUntil(condition, maxTicks)`, `awaitStableTick`, and `tryAwaitUntil` for
things the server does on its own schedule. `run`/`call` execute on the world thread and drive ticks
until the task completes. `blockComponent` returns the live component and must be called on the
world thread.

`read(task, timeout)` is the counterpart to `call`: it runs on the world thread too, but drives
**no** ticks and waits in real time for one something else produces. It is what the assertion layer
reads through. `isFrozen()` reports whether base ticking is stopped — the state `freeze()` and
`resume()` switch between, not whether ticks happen to be draining right now.

`awaitUntil(condition, description, timeout)` is the three-argument overload: it polls the same way
but names what was being waited for when it fails, reports how far the world advanced during the
wait and the world's tick control beside it, and gives up at once on a world that can no longer
advance rather than spending the whole timeout reaching the same answer. The two-argument form
deliberately does none of that and stays as it is —
`step` calls it, so a version that gave up on a world nothing was currently advancing would abandon
precisely the frozen world `step` exists to drive.

Freezing is sticky until `resume()`, and the server is shared, so restore it in a `finally`.

## TestPlayer

Connects over the server's real QUIC transport and completes the development login. Everything
needed ships in the Hytale server jar.

```java
try (TestPlayer player = server.join("Alice")) {
    player.onServer().grantPermissions("mymod.command");
    player.chat().say("/mymod hello");
}
```

`join(name, uuid)` pins the identity — permissions, bans and world data are keyed by uuid, so a
random one is a different player every run.

Things the wire format demands, learned by measuring a real client:

- angles are **radians**; the API takes degrees and converts
- movement sends an absolute position every ~16.7ms and never populates `relativePosition` or
  `wishMovement`
- normal movement reports `running`, not `walking`
- inventory section ids are **negative**
- the login is a sequence: wait for each server prompt rather than sending the lot

`PROTOCOL_CRC` is a literal pinned to the server build; a Hytale update breaks joining until it is
re-read from `InitialPacketHandler`.

## The inbox

`player.inbox()` is the other direction from the sends. Its waits return the packet, so a test reads
what the server actually said:

```java
ClientOpenWindow window = player.inbox().await(ClientOpenWindow.class, Duration.ofSeconds(5));
```

`of(type)`, `last(type)`, `has(type)`, `names()` and `messages()` read what has already arrived;
`await`, `awaitCount` and `awaitMessage` block for it. Reads cover the whole connection, login
included, and an `await` that matches something already received returns it at once — a wait that
only looked forward would miss a packet that arrived while the caller was still setting up.

When only new traffic counts, take a view **before** the action rather than discarding history.
Every packet is stamped with the moment it arrived, so `sinceNow()` and `since(instant)` are just
starting points into the one stream:

```java
Inbox replies = player.inbox().sinceNow();
player.chat().say("/mymod hello");
String reply = replies.awaitMessage(m -> m.contains("mymod.hello"), Duration.ofSeconds(5));
```

`packets()` hands back each one as a `ReceivedPacket` — its name, the decoded packet, and
`arrivedAt()`. Payloads over 64 KiB are not decoded, so those carry a null packet and are counted
by name only.

The waits poll in real time and never advance the world, the same contract as
`TestWorld.tryAwaitUntil`. On a frozen world, drive ticks instead:
`world.stepUntil(() -> player.inbox().has(Type.class), 200)`. A login is the exception — it drives
ticks itself, because a join has to work whatever a test did to the world.

## Assertions

`assertOnServer` and `assertOnBot` are static, in `...testkit.assertions.HyUnitAssertions`, and throw
plain `AssertionError`. That keeps the no-test-framework rule intact — the messages are what a runner
shows, and there is nothing here for JUnit to own.

```java
import static net.haro0.hytale.hyunit.testkit.assertions.HyUnitAssertions.*;

assertOnServer(world).block(10, 64, 10).is("Stone");
assertOnServer(player).position().is(10, 64, 10, 0.5);
assertOnBot(player).message(text -> text.contains("mymod.hello"));
```

There are three entries because there are two different questions, and one of them has two subjects.
`assertOnServer(world)` and `assertOnServer(player)` read what the server holds. `assertOnBot(player)`
reads what the player was told. **Prefer the server.** A simulated player's send is a request the
server may decline, so the packet leaving is not evidence anything happened; `assertOnBot` is for
when the traffic itself is the behaviour under test — a command's reply, a kick, a window the server
opens. Its reads outlive the connection, which is what makes asserting on what arrived before a
disconnect possible at all.

**Nothing here advances the world.** Every server-side read is queued onto the world thread and
waited for in real time, because an assertion that steps ticks changes the state it claims to be
reporting. That is enforced by `AssertionsNeverAdvanceTimeTest`, which reads the compiled classes and
fails on a call to anything that drives the world.

The price is that on a **frozen** world nothing drains the read, so the only answer a default
assertion can give there is that the world is frozen. `.stepping(n)` is what buys ticks for it:

```java
world.freeze();
assertOnServer(world).stepping(20).entity().withComponent(NPCEntity.getComponentType()).count(3);
```

`.stepping(n)` is only legal on a frozen world — on a running one, seizing manual control would
compress over a second of game time into a handful of ticks. It drives one tick at a time and queues
the observation before each, so the ticks a test consumes are a function of the test rather than of
the scheduler. It spends at most `n + 1`: the caller buys `n`, and one more is issued to drain the
observation of the last of them, which is otherwise unobservable.

Waiting depends on what is being asserted, and every terminal declares which it is rather than
having it inferred from its name:

- **Positive** assertions poll until they hold or the timeout expires, five seconds by default.
  `.within(duration)` changes that.
- **Negative** ones — absence, non-change, inequality — are evaluated **exactly once** and never
  waited on. Polling until an absence holds would pass on the first look, before whatever is being
  denied had a chance to appear.

So `.within` on a negative **throws**. It is writable, and `assertOnBot(p).within(ofSeconds(5))
.neverReceived(X.class)` reads as "for five seconds, X never arrives" — but under one-shot evaluation
it would take a single instant snapshot and pass trivially, which is the worst thing an assertion
layer can do. To assert an absence after a settling period, say so: `.after(duration)` waits and then
looks once. For the same reason `.count(0)` and `.receivedExactly(X, 0)` throw and point at
`.absent()` and `.neverReceived()` — a count of zero is an absence wearing an equality.

`.stepping`, `.within` and `.after` configure the whole chain, so they are only valid on the entry
before a subject is chosen; `.within` and `.after` are mutually exclusive.

Nor does `TestWorld.call`, which waits for a tick something else produces rather than driving one —
so `run` and `setBlock` refuse a frozen world too. The caller that genuinely needs to advance it says
so by name, with `callDrivingTheWorld`.

Weather has four terminals because the engine holds three different answers.
`assertOnServer(world).weatherAt(x, y, z, id)` reports what the sky is doing at a place — no player
needed, since an environment belongs to the block — `weatherIn(environment, id)` the same by biome,
`weatherIsForcedTo(id)` whether something overrode it, and `assertOnServer(bot).weatherIs(id)` what a
client was actually told. The last is the only one that tests the wire, and where it disagrees with
the first, that disagreement is the bug.

`PlayerOnServer.component()` and `PlayerOnServer.position()` do not advance the world either. They
wait up to five seconds for a tick something else produces, so on a frozen world they throw rather
than stepping it to satisfy themselves. Step the world first with `world.step(n)`, or assert through
`assertOnServer(player)`, whose `.stepping(n)` buys a bounded number of ticks for exactly this —
`.stepping` belongs to an assertion chain and is not available on a reader.

## The to-server surface

All **144** packets this server build accepts from a client are reachable. `ToServerCoverageTest`
derives that number from `PacketRegistry` and asserts equality, not a floor, so a Hytale update that
adds or drops a packet fails the build and names it.

Breadth is not fidelity. Read the next section before trusting any of it.

### Tier 1 — modelled sends (59)

Hand-written methods for the 59 packets behind the eight core facades — 34 core-play, 25 session
and media. They take ordinary values — coordinates, degrees, slot indices, ids — and populate the
packet the way the code's author believes a client does.

They are grouped behind eight facades on `TestPlayer`, reached the same way the tooling facades are.
Every method on every facade returns the player, so a facade hop never breaks a chain.

Every facade is named `Bot` plus the accessor that reaches it — one rule, tooling facades included.
`Bot` rather than `Player` because a test about inventories imports Hytale's `Inventory`,
`Interaction`, `BuilderTool` and `TriggerVolume`, and a facade should never be the ambiguous one in
that file. `TestPlayer` is still the type you hold; `Bot` is the shorthand its facades carry, the
same word the `botServer` task and `BotConnections` already use for a simulated player.

| Facade | Reached by | Covers |
|---|---|---|
| `BotMovement` | `movement()` | absolute moves, turning in place, walking a path, riding, and where the player's last sent position is remembered |
| `BotInteraction` | `interaction()` | mouse gestures, block placement, emotes, client-side state |
| `BotInventory` | `inventory()` | slots, stacks, hotbar rows, the creative menu |
| `BotUi` | `ui()` | windows, server-defined pages and HUD widgets |
| `BotChat` | `chat()` | chat, commands, completion requests, language |
| `BotSession` | `session()` | login stages, keepalive reply, disconnect, server access |
| `BotWorldMap` | `worldMap()` | map markers, map teleports, map visibility |
| `BotMedia` | `media()` | voice, streams, machinima, the fly camera |

```java
player.movement().walkTo(x, y, z);
player.inventory().dropItem(BotInventory.HOTBAR_SECTION, 0, 1);
player.chat().say("/mymod hello");
```

The split follows what the packets are, not what class they arrived in: `removeMapMarker` sits on
`worldMap()` beside `createMapMarker` even though its calibration area is still `interaction`, and
the window packets sit on `ui()` rather than `inventory()` because a window is a surface the server
opened rather than a section of the player's own inventory.

Anything phrased in a facade's vocabulary lives on that facade, whether or not it sends. The
`HOTBAR_SECTION`, `STORAGE_SECTION`, `ARMOR_SECTION` and `UTILITY_SECTION` constants are on
`BotInventory`, as is `activeSlot(int)`, which sets the slot locally and sends nothing. The
cosmetics — `BotSession.cachedSkin(uuid)`, `BotSession.defaultSkin()` and
`session().skin(skin)` — are on `session()` rather than an appearance facade of their own, because
there is no to-server appearance packet: a skin reaches the wire exactly once, as a field of
`InsecurePlayerOptions`, which is a login stage already on that facade.

What is left flat on `TestPlayer` is lifecycle and identity: `join`, `close`, `position`,
`username`, `uuid`, `playerRef`, `component`, `send`, and `inbox()` for the other direction. So is
`grantPermissions`, the one member that neither sends nor reads: it writes server-side state keyed
by this player's uuid, the same subject as `playerRef` and `component`, and putting it behind a
facade named after packets it does not send would be worse than the exception.

The packets the private `login()` sequence sends (`sendConnect`, `sendPlayerOptions`,
`requestAssets`, `viewRadius`, `setupFinalize`, `clientReady`) are also public, on `session()`.
`login()` calls them, so the bytes are identical, but they are **stages, not a recipe**: the waits
between them are load-bearing and calling them in sequence yourself does not reproduce a login.

### Semantic actions (12)

Intent rather than packets, marked `@SemanticAction` and returning the player for chaining:

```java
player.movement().moveForward(5);
player.inventory().selectHotbarSlot(3).interaction().useHeldItem("Tool_Pickaxe_Iron");
```

| Facade | Actions |
|---|---|
| `movement()` | `moveForward`, `moveBackward`, `strafe`, `sneak`, `sprint`, `stop`, `jump` |
| `interaction()` | `attack`, `interact`, `useHeldItem` |
| `inventory()` | `selectHotbarSlot`, `drop` |

Each sits on the facade whose vocabulary it speaks, beside the typed send it is built from — the
same rule the rest of the surface follows. It costs a facade hop mid-sentence, which is the price of
there being one place to look for everything a player does with its position.

Each one is implemented by calling a tier-1 send on the same facade; none constructs a packet
inline. The marker is enforced, not decorative — `SemanticActionsTest` reflects over it and fails
any method that returns something other than `TestPlayer`, takes a `com.hypixel.hytale.protocol`
type, or takes a parameter whose **name** is outside a fixed world-unit vocabulary: `blocks`,
`degrees`, `yaw`, `pitch`, `x`, `y`, `z`, `seconds`, `hotbarSlot`, `itemId`, `blockTypeId`,
`quantity`.

The name rule is there because the type rule cannot see a protocol handle passed as an `int` — a
window id, an inventory section id and a distance in blocks are all `int`, so a wire operation could
wear the marker and pass. It is an allow-list rather than a list of banned names, so a new parameter
has to be argued into the vocabulary rather than merely avoid a blocklist, and `hyunit-testkit`
compiles with `-parameters` to make the names visible; the test fails on `arg0` rather than passing
vacuously.

That rule is what leaves `swapSlots` and `clickWindowSlot` unmarked: a section id is a negative
magic number and a window id is assigned by the server, and a player cannot express either.
`selectHotbarSlot(hotbarSlot)` and `drop(hotbarSlot, quantity)` are marked, on the same facade — a
place on the player's own hotbar is something they see and point at, which a bare `slot` with no
section beside it is not.

### Tier 2 — tooling facades (85)

The asset editor, builder tools, trigger volumes and point tool are a large, undocumented set that
moves wholesale with the game, and no recording of any of them exists. Rather than invent a parameter
list, each packet gets a typed door that takes the packet:

```java
player.builderTools().stackArea(packet);
player.assetEditor().createAsset(packet);
player.triggerVolumes().create(packet);
player.pointTools().create(packet);
```

Naming the *type* and never a field is deliberate: when Hytale renames a field, the caller's own
packet construction stops compiling, which is where that breakage belongs.

Each of these is one generated class, never hand-edited, carrying the calibration marker at type
level. `ToolSendsGenerator` is committed beside its output and `GeneratedSourcesUpToDateTest` re-runs
it and demands byte-identical results, so a Hytale packet-set change arrives as a diff a human reads
instead of as silent drift — and an edit to the generated file fails the same test.

That leaves nowhere to hand-write a modelled tool action, which is deliberate: nothing has needed
one, and the usual generated-base-plus-subclass split is mechanical to reintroduce when something
does. Emit the class as an abstract `Bot*Sends` and hand-write the `Bot*` subclass, so
`assetEditor()`, `builderTools()`, `triggerVolumes()` and `pointTools()` keep returning the type they
return today.

`send(anyToServerPacket)` remains, and always works.

## Calibration status — what `@Uncalibrated` means

**`@Uncalibrated` means the wire shape was derived from Hytale's protocol definitions and has never
been checked against a recording of a real client.** The server accepts it. That is all it means.
Fields may be populated wrongly, left null where a client sets them, or sent at a cadence no client
uses, and none of that makes the server complain — this project already spent weeks sending
plausible-looking movement no client ever sends.

**174 published members are marked `@Uncalibrated`, and no area has been calibrated yet.**
Everything the 144-packet surface added is marked. Only the handful of movement and login facts listed
above, measured against a real client before that work, is evidence-backed.

In particular, **`jump()`'s gravity arc is invented, not measured.** The arc assertions in
`SemanticActionsTest` are a regression lock — they prove the simulation still does what it did
yesterday, and are not evidence that Hytale behaves that way. Treat "the server did not disconnect"
as non-evidence.

Annotated members may change shape, including in a caller-breaking way, without a major version.
That is stated in the annotation's own Javadoc, which is the authority — there is no status table
here to drift out of date. To see whether something is calibrated, look at the member's Javadoc, or
at whether `hyunit-testkit-junit5/src/test/resources/calibration/` contains its area's capture.

The table below is derived from the annotations by `CalibrationStatusTest`, which fails the build if
this file and the code disagree, so it cannot go stale:

<!-- calibration-status:begin -->
| Area | Members awaiting a capture |
|---|---|
| `asset-editor` | 31 |
| `builder-tools` | 27 |
| `interaction` | 21 |
| `trigger-volumes` | 21 |
| `movement` | 20 |
| `inventory` | 18 |
| `session` | 12 |
| `point-tools` | 10 |
| `media` | 7 |
| `worldmap` | 4 |
| `chat` | 3 |
<!-- calibration-status:end -->

### The graduation path

An area name is the file name of the capture that retires it.

1. Record it with a real client — see [`hyunit-calibration`](../hyunit-calibration/README.md) — and
   commit the capture under `hyunit-testkit-junit5/src/test/resources/calibration/`.
2. Write the calibration test from the capture's per-field population counts.
3. Drop `@Uncalibrated` from the members that capture covers and lower
   `calibration/uncalibrated-count.txt` in the same change.

Three guards make each half of that mandatory. `CalibrationStatusTest` fails when a send is neither
marked nor covered by a capture, and fails again when an annotation is still present after its
capture lands — so a capture cannot be committed and quietly ignored. The count in
`uncalibrated-count.txt` is a **ratchet**: it is a maximum, so it trips on additions, and it comes
down only when evidence arrives. `ApiSurfaceTest` holds the whole published surface to the committed
snapshot at `hyunit-testkit/api/hyunit-testkit.api`, regenerated with
`./gradlew :hyunit-testkit-junit5:apiDump`, because this build has no binary-compatibility tooling.

Calibration is the next step, and none of it has happened yet.
