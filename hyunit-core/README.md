# hyunit-core

The bytecode transforms, and nothing else. Published, but not meant as a direct dependency —
it arrives transitively and exists so the Gradle plugin and the testkit can share it.

## What it does

`World.tick(float)` is protected and the server drives its own loop, so HyUnit rewrites `World`
as it loads:

- adds a `worldTicker` field, initialised after the `super(...)` call in each constructor
- renames the existing `tick(float)` to `originalTick(float)`, keeping its body
- injects a `tick(float)` that routes through `WorldTicker`
- inside `WorldTicker`, rewrites `world.tick(dt)` to `world.originalTick(dt)` so it runs the real
  logic instead of recursing

`WorldTicker` is declared in `com.hypixel.hytale.server.core.universe.world` — Hytale's own package
— because `originalTick` is protected and nothing outside it could call it.

`AuthModeTransformer` rewrites the two auth-mode reads in `InitialPacketHandler` so connections
presenting `BotConnections.SENTINEL` take the development login. That is what lets a simulated
player join a server running in `authenticated` mode, the only mode a retail client accepts.
Connections admitted this way are **not authenticated**.

## Contents

| Class | Role |
|---|---|
| `WorldTransformer` | The `World`/`WorldTicker` rewrite. |
| `WorldTicker` | Manual tick control: freeze, step, resume. |
| `AuthModeTransformer` | Per-connection auth-mode override. |
| `BotConnections` | Decides which connections are simulated players. |
| `WorldTickers` | Reflective lookup of a world's ticker. No consumer since the runtime plugin was removed. |

Depends on ASM and the Hytale server jar. No test-framework code.
