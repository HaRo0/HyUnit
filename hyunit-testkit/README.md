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
    player.chat("/mymod hello");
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
