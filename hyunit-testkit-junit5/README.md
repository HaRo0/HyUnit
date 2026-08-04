# hyunit-testkit-junit5

**This is the artifact you depend on.** Everything else arrives transitively.

```groovy
hyunitTestImplementation 'net.haro0.hytale:hyunit-testkit-junit5:0.1.0'
```

The module wears two hats:

- `src/main` — the published JUnit 5 adapter. Three classes, genuinely thin.
- `src/test` — HyUnit's own test suite, plus `ManualBotServer`. Never published.

## Using it

Extend `HytaleServerTest` and the server boots once for the whole JVM. Declare `TestServer` or
`TestWorld` as a test parameter and `HytaleServerExtension` injects it.

```java
class FurnaceTest extends HytaleServerTest {

    @Test
    void smeltsCobalt(TestWorld world) {
        world.loadChunkTicking(0, 0);
        world.setBlock(0, 180, 0, "Bench_Furnace");
        world.step(5);
    }
}
```

`HytaleBootSessionListener` is registered as a `LauncherSessionListener` via `META-INF/services`,
so JUnit runs it before loading any test class — early enough to install the transform. It only
does so when `hyunit.autoInstallAgent` is set, which the Gradle plugin sets for you.

## When a test cannot share the server

One server per JVM is what makes a suite take seconds instead of minutes, but a test that dirties
the server in a way later tests would notice has nowhere to put that mess. `@FreshServer` is that
place:

```java
@FreshServer
class SpawnFloodTest extends HytaleServerTest {

    @Test
    void tenThousandEntitiesDoNotBreakTheTicker(TestWorld world) { ... }
}
```

The annotated class runs in a **JVM of its own**, so it gets a freshly booted server with its own
`Universe`, its own entity stores and none of another test's static state. A fresh process is the
only isolation available: the engine holds `HytaleServer` and `Universe` in `private static` fields
and stopping a server terminates the JVM, so no second server can exist beside the first.

Two things it does not promise. It is **not a fresh world directory** — the server writes its
universe relative to the working directory, which the build sets once per task, so saved chunks
survive from one annotated class to the next within a run; generate the terrain you need rather than
assume it. And it is **not free** — every annotated class pays a full server boot. Reach for it when
a test genuinely cannot share, not when one merely looks risky.

The plugin runs these in `hyunitFreshServerTest`, one JVM per class, and excludes them from
`hyunitTest`. Running `hyunitTest` triggers it afterwards, so a tagged test cannot be silently
skipped by the command you actually type. They run **one at a time** — a fresh JVM is the same
single server booted again, not a second one running alongside.

## Waiting on the server

Tests that wait for something the server sends on its own schedule — keepalives, player-list
announcements — must wait in real time. Driving ticks with `stepUntil` synchronises on ticks and
can outrun delivery. Use `world.tryAwaitUntil(...)` and assert afterwards.

## Manual inspection

```
./gradlew :hyunit-testkit-junit5:botServer
```

Boots a server with bots connected and holds it open, in `authenticated` mode so a real client can
join. Options: `-Pbots`, `-PholdSeconds`, `-PbotName`, `-PbotUuid`, `-Pport`, `-PauthMode`,
`-PcleanServerDir`. The working directory is kept between runs so credentials and
world state survive.

## Guard

`src/guardTest/NoHyUnitUsageTest` runs without `hyunit.autoInstallAgent`, proving the published
listener leaves alone a consumer who merely has the testkit on their classpath. It keeps
`-XX:-EnableDynamicAgentLoading`: nothing attaches an agent at runtime any more, and that flag is
what would fail the guard if anything started to again.
