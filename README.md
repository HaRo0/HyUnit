# HyUnit

A unit-testing library for Hytale mods. It boots a **real Hytale server** inside your test JVM
and gives your tests deterministic control over it — step the world an exact number of ticks,
place blocks, inspect block entities, and connect simulated players that can run commands.

```java
class FurnaceTest extends HytaleServerTest {

    @Test
    void smeltsCobalt(TestWorld world) {
        world.loadChunkTicking(0, 0);
        world.setBlock(0, 180, 0, "Bench_Furnace");
        world.step(5);

        world.run(() -> {
            var furnace = world.blockComponent(0, 180, 0, ProcessingBenchBlock.getComponentType());
            furnace.getFuelContainer().addItemStack(new ItemStack("Ingredient_Charcoal", 64));
            furnace.getInputContainer().addItemStack(new ItemStack("Ore_Cobalt", 25));
        });
    }

    @Test
    void aPlayerCanRunMyCommand(TestServer server) throws Exception {
        try (TestPlayer player = server.join("Tester")) {
            player.onServer().grantPermissions("mymod.command");
            player.chat().say("/mymod hello");
        }
    }
}
```

## Requirements

- A local Hytale installation (the tests need `Assets.zip`, which ships with the game).
- Java 25, matching the runtime Hytale uses.
- Currently **Windows only** for automatic asset discovery — see [Limitations](#limitations).

## Setup

HyUnit assumes you already have a Hytale mod project using the
[`hytale-mod`](https://maven.hytale-modding.info) Gradle plugin. On top of that, four
declarations are all you need.

**`settings.gradle`** — make the HyUnit plugin resolvable:

```groovy
pluginManagement {
    repositories {
        gradlePluginPortal()
        maven { url 'https://maven.haro0.net/releases' }
    }
}
```

**`build.gradle`** — apply the plugin, add the repository, add the testkit:

```groovy
plugins {
    id 'hytale-mod' version '0.8.1'
    id 'net.haro0.hyunit' version '0.1.0'
}

repositories {
    maven { url 'https://maven.haro0.net/releases' }
}

dependencies {
    hyunitTestImplementation 'net.haro0.hytale:hyunit-testkit-junit5:0.1.0'
    hyunitTestImplementation 'org.junit.jupiter:junit-jupiter:5.11.3'
}
```

That is the whole setup. There is no `test { }` block to copy: the plugin registers everything
the server needs.

## Writing tests

Put server-booting tests in **`src/hyunitTest/java`** and run them with `./gradlew hyunitTest`.
`check` depends on the task, so `./gradlew build` runs them too.

They live outside the standard `test` source set on purpose. Booting a server takes a few
seconds, cannot run in parallel, and needs JVM arguments your ordinary unit tests should not
carry. Your fast `test` task stays fast and untouched.

Extend `HytaleServerTest` and the server boots once for the whole JVM. Declare `TestServer` or
`TestWorld` as a test parameter and it is injected.

### Controlling time

By default the world ticks as the engine normally drives it. For a deterministic count, freeze it
first:

```java
world.freeze();
long before = world.awaitStableTick(Duration.ofMillis(300), Duration.ofSeconds(5));
world.step(100);
assertEquals(before + 100, world.tick());
world.resume();
```

`step(n)` drives exactly `n` ticks. `stepUntil(condition, maxTicks)` steps in batches until
something becomes true — use it for work that finishes on game time or on another thread, such
as smelting or chunk generation, instead of guessing a tick count.

Freezing is sticky until `resume()`, and the server is shared for the whole JVM, so restore it in
a `finally` block if other tests need normal ticking.

### Working with the world

`run(Runnable)` and `call(Supplier)` execute on the world thread and drive ticks until the task
completes, so exceptions surface in your test instead of vanishing.

`blockComponent(x, y, z, type)` returns the **live** component from the store, so mutating it
changes the world. It must be called on the world thread — inside `run` or `call`.

`loadChunkTicking(x, z)` loads a chunk and keeps it ticking. A server with no players nearby does
not keep arbitrary chunks alive, so per-tick block systems like furnace processing never run
without this.

If something is not covered, `world.raw()` returns the engine `World` and `world.ticker()` the
underlying ticker.

### Simulated players

`server.join(name)` connects a player over the server's real QUIC transport and blocks until its
entity is live in the world. Everything needed ships in the Hytale server jar, so there is no
extra dependency.

```java
try (TestPlayer player = server.join("Alice")) {
    player.onServer().grantPermissions("mymod.command");
    player.chat().say("/mymod hello");
    String reply = player.inbox().awaitMessage(m -> m.contains("mymod.hello.success"),
        Duration.ofSeconds(5));
}
```

A freshly connected player has **no permissions at all**, so commands are refused with
`server.commands.parsing.error.noPermissionForCommand` until you call `grantPermissions`.

### What the server sent back

`player.inbox()` is everything the server has sent, and its waits **return the packet** rather than
only reporting that one arrived:

```java
ClientOpenWindow window = player.inbox().await(ClientOpenWindow.class, Duration.ofSeconds(5));
assertEquals(WindowType.Chest, window.windowType);          // read the packet's fields

player.inbox().of(ServerMessage.class);   // decoded packets of one type
player.inbox().messages();                // the text of every server message
player.inbox().names();                   // everything that arrived, for debugging
player.inbox().last(UpdateHealth.class);  // the server's latest word
```

Reads cover the whole connection, login included. When only new traffic counts, take a view
**before** the action instead of clearing anything — every packet is stamped with the moment it
arrived, so a view is just a starting point:

```java
Inbox replies = player.inbox().sinceNow();
player.chat().say("/mymod hello");
String reply = replies.awaitMessage(m -> m.contains("mymod.hello"), Duration.ofSeconds(5));
```

Views share one stream, so the player's own `inbox()` still sees everything, and any number can be
open at once. `inbox().packets()` gives each one as a `ReceivedPacket` with its `arrivedAt()`.

The waits poll in real time and never advance the world. On a world you have frozen, drive ticks
instead — `world.stepUntil(() -> player.inbox().has(Type.class), 200)` — and read afterwards.

Payloads over 64 KiB are not decoded — the login asset stream is hundreds of kilobytes per packet —
but they still appear in `names()`.

Multiple players can be connected at once, and the server's keepalive pings are answered
automatically.

### Player actions

The typed sends are grouped behind facades — `movement()`, `interaction()`, `inventory()`, `ui()`,
`chat()`, `session()`, `worldMap()`, `media()` — and every one of them returns the player, so a
facade hop never breaks a chain.

```java
player.movement().moveTo(x, y, z);          // absolute position
player.movement().lookAt(yaw, pitch);       // turn in place
player.movement().move(x, y, z, yaw, pitch);

player.interaction().breakBlock(x, y, z);   // left press + release
player.interaction().useBlock(x, y, z);     // right press + release
player.interaction().clickBlock(x, y, z, MouseButtonType.Left, MouseButtonState.Pressed);
player.interaction().placeBlock(x, y, z, blockTypeId);

player.inventory().activeSlot(0);           // which slot interactions report
player.inventory().dropItem(BotInventory.HOTBAR_SECTION, 0, 1);
player.inventory().moveItem(BotInventory.HOTBAR_SECTION, 0, 1,
    BotInventory.STORAGE_SECTION, 0);

player.send(anyToServerPacket);             // raw escape hatch, always available
```

Those all put a packet on the wire. What the **server** holds is a separate facade, `onServer()`,
which bypasses the protocol entirely:

```java
player.onServer().position();               // where the server actually has the player
player.onServer().joined();                 // is the entity live in the world
player.onServer().component(SomeComponent.getComponentType());
player.onServer().grantPermissions("mymod.command");
```

The split is worth internalising, because it is the difference between what the bot *claimed* and
what is *true*: `movement().moveTo(x, y, z)` asks the server to move the player and the server may
decline it, while `onServer().position()` reports where the player ended up. So a test asserts on
`onServer()` and acts through the `Bot*` facades. `inbox()` is the third relationship — what the
server sent back.

`position()` and `component()` read without advancing the world, so on a world you have frozen they
throw rather than quietly stepping it — a reader that moved the clock would change the thing it was
asked to report. Step it yourself first, or assert through `assertOnServer(player)`, whose
`.stepping(n)` buys a bounded number of ticks. The same is true of `world.call(...)`, `setBlock` and
`run` — waiting is the default everywhere, and `world.callDrivingTheWorld(...)` is how a caller says
it means to advance the clock.

A test is not limited to the world the server booted:

```java
TestWorld arena = server.createWorld("arena");   // removed, with its save data, after the test
TestWorld hub   = server.world("hub");           // resolved or created, and kept
```

Each world ticks independently, so one can be frozen while another runs. Worlds are not cheap — each
carries its own chunks, entities and worldgen — so a test that creates them wants `@FreshServer` and
a heap to match.

Two things the server is strict about, both of which **disconnect the player** if you get them
wrong:

- **Inventory section ids are negative.** Use the `HOTBAR_SECTION`, `STORAGE_SECTION`,
  `ARMOR_SECTION` and `UTILITY_SECTION` constants on `BotInventory`; a section the player does not
  have gives "Invalid inventory section ID".
- **`inventory().selectSlot` must accompany a real interaction.** A bare hotbar-change packet is rejected with
  "Attempted to change the hotbar slot without an interaction". Use `inventory().activeSlot(int)`,
  which sets the slot locally without sending anything, unless the packet itself is what you are
  testing.

Movement is validated server-side, so assert on `position()` rather than assuming a move took
effect. Whether a break or place actually changes the world depends on reach, tool and gamemode
checks that HyUnit does not set up — the packets are accepted, but the outcome is the server's
call. When you want world state rather than client behaviour, use `TestWorld.setBlock`.

### Semantic actions

Movement, interaction and inventory also read as intent, in world units, chained:

```java
player.movement().moveForward(5);
player.movement().jump();
player.inventory().selectHotbarSlot(3).interaction().useHeldItem("Tool_Pickaxe_Iron");
```

`movement()` has `moveForward`, `moveBackward`, `strafe`, `sneak`, `sprint`, `stop` and `jump`;
`interaction()` has `attack`, `interact` and `useHeldItem`; `inventory()` has `selectHotbarSlot` and
`drop`. Each sits on the facade whose vocabulary it speaks, and is implemented by a typed send
there rather than by building a packet inline.

A test enforces that, down to the parameter names: a semantic action may take a distance, an angle,
a coordinate, a place on the player's own hotbar, an item id or a count, and nothing else. An
identifier the server assigned is not intent, which is why swapping slots within a section is
`inventory().swapSlots(...)` and clicking inside an open window is `ui().clickWindowSlot(...)`.

### The whole to-server protocol

All **139** packets this server build accepts from a client are reachable through a typed method —
54 modelled sends across eight core-play facades on `TestPlayer`, and 85 typed passthrough sends on
four tooling facades:

```java
player.assetEditor().createAsset(packet);
player.builderTools().stackArea(packet);
player.triggerVolumes().create(packet);
player.pointTools().create(packet);
```

That number is derived from the server's own `PacketRegistry` by a test that asserts equality, so a
Hytale update which changes the packet set fails the build and names what moved.

**Reach is not fidelity.** Almost all of that surface is marked `@Uncalibrated`, which means its
wire shape was derived from Hytale's protocol definitions and has *never* been checked against a
recording of a real client. The server accepting a packet is not evidence that a client would have
sent it that way — `jump()`'s gravity arc, for one, is invented rather than measured. Annotated
methods may change shape without a major version. See
[`hyunit-testkit`](hyunit-testkit/README.md#calibration-status--what-uncalibrated-means) for how to
read the status and [`hyunit-calibration`](hyunit-calibration/README.md) for how to retire it.

## Inspecting a bot

A retail Hytale client **cannot** join a server that simulated players can join. The auth modes are
mutually exclusive:

| Mode | Retail client | Simulated players |
|---|---|---|
| `authenticated` | connects | rejected — `InsecurePlayerOptions` is answered with `unexpectedPacket` |
| `insecure` | refuses: "Server requires development mode which is not supported in this build" | connect |
| `offline` | — | one player only, and it must be the world owner |

What the client objects to is `RequestInsecurePlayerOptions`, which the server sends whenever auth
mode is not `authenticated`. There is no flag to suppress it — that packet *is* the request. A bot
needs that flow and cannot perform the authenticated one, which requires real session tokens.

So inspection is terminal-side rather than in-game:

```
./gradlew :hyunit-testkit-junit5:botServer -Pbots=2 -PsimulateVisitor=true
```

That connects the bots plus a third simulated player, prints spawn coordinates and the server's
player count, then walks the bots and reports how far each moved. `PlayerVisibilityTest` is the
assertion form: it proves one connected client is told about another by uuid, which the server does
only for a player that genuinely spawned.

## Without JUnit

The `hyunit-testkit` artifact has no test-framework dependency; `hyunit-testkit-junit5` is a thin
adapter. Whatever the runner, launch the JVM with the agent:

```
-javaagent:hyunit-testkit.jar
```

```java
TestServer server = TestServer.boot();
```

The Gradle plugin passes the argument for you. It cannot be done from code: the transform adds a
field to `World`, a class the JVM has already defined cannot gain one, and by the time any of your
code runs `World` may already have loaded. `TestServer.requireAgent()` says so plainly rather than
letting the run fail later for a reason that looks unrelated.

## Modules

| Module | Published | Contents |
|---|---|---|
| [`hyunit-testkit`](hyunit-testkit/README.md) | yes | `TestServer`, `TestWorld`, `TestPlayer`, and the bytecode transforms. No test-framework dependency. |
| [`hyunit-testkit-junit5`](hyunit-testkit-junit5/README.md) | yes | JUnit 5 extension, parameter injection, `HytaleServerTest`. |
| [`net.haro0.hyunit`](hyunit-gradle-plugin/README.md) | yes | Gradle plugin registering the `hyunitTest` task. |
| [`hyunit-calibration`](hyunit-calibration/README.md) | no | Plugin that records real client traffic, for matching the simulated player to it. |

Depend on `hyunit-testkit-junit5` and the rest arrives transitively.

Every module applies the `hytale-mod` Gradle plugin, and every one of them needs it: `hyunit-testkit`
and `hyunit-calibration` compile against engine types, and `hyunit-testkit-junit5` relies on it
bringing `java-library`.

## Limitations

- **Automatic asset discovery is Windows-only.** The default path is
  `%APPDATA%/Hytale/install/<patchline>/package/game/latest/Assets.zip`. On another platform set
  it explicitly:

  ```groovy
  hyunit {
      assets = '/path/to/Assets.zip'
  }
  ```

- **Pinned to a Hytale build.** The server rejects a connection whose protocol CRC does not match
  its own, and that value is a constant inside the server. HyUnit currently hardcodes it, so a
  Hytale update can break simulated players until HyUnit is updated.

- **Almost nothing on the player surface is calibrated.** Every to-server packet is reachable, but
  only the movement and login facts HyUnit measured against a real client are known to match one.
  The rest is marked `@Uncalibrated` and is plausible rather than verified. Calibration is the next
  piece of work and no area has been done yet.

- **One server per JVM**, shared by every test, and stopping it terminates the JVM. Tests that
  change global state — freezing the world, world config — should restore it afterwards.

- **`maven.haro0.net` does not exist yet.** Until it does, build from source and use
  `./gradlew publishToMavenLocal`, then add `mavenLocal()` to your repositories.

## Building from source

```
./gradlew build
```

This compiles every module and runs HyUnit's own tests against a real server.

To check the setup documented above still works for a consumer, publish and run the probe:

```
./gradlew publishToMavenLocal
./gradlew -p hyunit-gradle-plugin publishToMavenLocal
./gradlew -p hyunit-gradle-plugin consumerProbe
```

That builds a throwaway project declaring exactly what this README tells you to declare, resolves
it all from `mavenLocal()`, and boots a server through it — so the instructions cannot silently rot.
It reads what was last published, which is why both publish steps come first.

## License

See [LICENSE](LICENSE).
