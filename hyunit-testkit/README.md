# hyunit-testkit

The machinery: boot a server, control the world, connect simulated players. **No test-framework
dependency** — deliberately, so runners other than JUnit can use it.

## Booting

```java
TestServer.installAgent();     // must run before any World class loads
TestServer server = TestServer.boot();
```

`boot()` calls `LateMain.lateMain(...)`, bypassing the early-plugin classloader because the agent
has already done the transforming. **One server per JVM**, shared by everything in it.

`installAgent()` must happen first. The transform adds a field to `World` at class-load time, so
once `World` has loaded it is too late — the call warns if it detects this. Under JUnit the adapter
handles it; elsewhere use `-javaagent:hyunit-testkit.jar`, which the jar's `Premain-Class` supports.

## TestWorld

`freeze()`, `step(n)`, `stepUntil(condition, maxTicks)`, `awaitStableTick`, and `tryAwaitUntil` for
things the server does on its own schedule. `run`/`call` execute on the world thread and drive ticks
until the task completes. `blockComponent` returns the live component and must be called on the
world thread.

Freezing is sticky until `resume()`, and the server is shared, so restore it in a `finally`.

## TestPlayer

Connects over the server's real QUIC transport and completes the development login. Everything
needed ships in the Hytale server jar.

```java
try (TestPlayer player = server.join("Alice")) {
    player.grantPermissions("mymod.command");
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

## The to-server surface

All **123** packets this server build accepts from a client are reachable. `ToServerCoverageTest`
derives that number from `PacketRegistry` and asserts equality, not a floor, so a Hytale update that
adds or drops a packet fails the build and names it.

Breadth is not fidelity. Read the next section before trusting any of it.

### Tier 1 — modelled sends (52)

Hand-written methods for the 32 core-play and 20 session/media packets. They take ordinary values —
coordinates, degrees, slot indices, ids — and populate the packet the way the code's author believes
a client does.

They are grouped behind eight facades on `TestPlayer`, reached the same way the tooling facades are.
Every method on every facade returns the player, so a facade hop never breaks a chain.

| Facade | Reached by | Covers |
|---|---|---|
| `MovementSends` | `movement()` | absolute moves, turning in place, walking a path, riding |
| `InteractionSends` | `interaction()` | mouse gestures, block placement, emotes, client-side state |
| `InventorySends` | `inventory()` | slots, stacks, hotbar rows, the creative menu |
| `UiSends` | `ui()` | windows and server-defined pages |
| `ChatSends` | `chat()` | chat, commands, completion requests, language |
| `SessionSends` | `session()` | login stages, keepalive reply, disconnect, server access |
| `WorldMapSends` | `worldMap()` | map markers, map teleports, map visibility |
| `MediaSends` | `media()` | voice, streams, machinima, the fly camera |

```java
player.movement().walkTo(x, y, z);
player.inventory().dropItem(InventorySends.HOTBAR_SECTION, 0, 1);
player.chat().say("/mymod hello");
```

The split follows what the packets are, not what class they arrived in: `removeMapMarker` sits on
`worldMap()` beside `createMapMarker` even though its calibration area is still `interaction`, and
the window packets sit on `ui()` rather than `inventory()` because a window is a surface the server
opened rather than a section of the player's own inventory.

Anything phrased in a facade's vocabulary lives on that facade, whether or not it sends. The
`HOTBAR_SECTION`, `STORAGE_SECTION`, `ARMOR_SECTION` and `UTILITY_SECTION` constants are on
`InventorySends`, as is `activeSlot(int)`, which sets the slot locally and sends nothing. The
cosmetics — `SessionSends.cachedSkin(uuid)`, `SessionSends.defaultSkin()` and
`session().skin(skin)` — are on `session()` rather than an appearance facade of their own, because
there is no to-server appearance packet: a skin reaches the wire exactly once, as a field of
`InsecurePlayerOptions`, which is a login stage already on that facade.

Lifecycle and identity stay flat on `TestPlayer`: `join`, `close`, `position`, `username`, `uuid`,
`playerRef`, `component`, `send`, `receivedPackets`, `inboundPacketNames`, `serverMessages`. So does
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
player.moveForward(5).strafe(-2).jump().attack();
```

`moveForward`, `moveBackward`, `strafe`, `sneak`, `sprint`, `stop`, `jump`, `attack`, `interact`,
`useHeldItem`, `selectHotbarSlot`, `drop`.

These stay flat on `TestPlayer` rather than moving to a facade: they express intent, several of them
cut across more than one facade, and a hop in the middle would ruin the sentence.

Each one is implemented by calling a tier-1 send on the relevant facade; none constructs a packet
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

That rule is what put `swapSlots` on `inventory()` and `clickWindowSlot` on `ui()` instead of here:
a section id is a negative magic number and a window id is assigned by the server, and a player
cannot express either. `selectHotbarSlot(hotbarSlot)` and `drop(hotbarSlot, quantity)` stayed —
a place on the player's own hotbar is something they see and point at, which a bare `slot` with no
section beside it is not.

### Tier 2 — tooling facades (71)

The asset editor, builder tools and trigger volumes are a large, undocumented set that moves
wholesale with the game, and no recording of any of them exists. Rather than invent a parameter
list, each packet gets a typed door that takes the packet:

```java
player.builderTools().stackArea(packet);
player.assetEditor().createAsset(packet);
player.triggerVolumes().create(packet);
```

Naming the *type* and never a field is deliberate: when Hytale renames a field, the caller's own
packet construction stops compiling, which is where that breakage belongs.

Unlike the tier-1 facades, each of these is a generated base (`*ToolSends.java`, never hand-edited)
plus a hand-written subclass
that survives regeneration and carries the calibration marker. `ToolSendsGenerator` is committed
beside its output and `GeneratedSendsUpToDateTest` re-runs it and demands byte-identical results, so
a Hytale packet-set change arrives as a diff a human reads instead of as silent drift.

`send(anyToServerPacket)` remains, and always works.

## Calibration status — what `@Uncalibrated` means

**`@Uncalibrated` means the wire shape was derived from Hytale's protocol definitions and has never
been checked against a recording of a real client.** The server accepts it. That is all it means.
Fields may be populated wrongly, left null where a client sets them, or sent at a cadence no client
uses, and none of that makes the server complain — this project already spent weeks sending
plausible-looking movement no client ever sends.

**147 published members are marked `@Uncalibrated`, and no area has been calibrated yet.**
Everything the 123-packet work added is marked. Only the handful of movement and login facts listed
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
| `asset-editor` | 30 |
| `builder-tools` | 25 |
| `trigger-volumes` | 19 |
| `inventory` | 18 |
| `interaction` | 17 |
| `movement` | 14 |
| `session` | 11 |
| `media` | 5 |
| `chat` | 4 |
| `worldmap` | 4 |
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
