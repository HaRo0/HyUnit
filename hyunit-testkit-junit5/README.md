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
