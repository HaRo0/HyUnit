# net.haro0.hyunit

The Gradle plugin consumers apply. A **separate included build**, not a subproject — it is pulled
in with `includeBuild` under `pluginManagement` in the root `settings.gradle`, so the `example`
module resolves it the way a real consumer resolves it from a repository.

## What it does

Registers a `hyunitTest` source set (`src/hyunitTest/java`) and a matching task, then wires up
everything a server needs so consumers do not have to:

- inherits `main`'s classpath, so a mod tests against what it compiles against
- sets `hyunit.autoInstallAgent`, which is what permits the boot listener to install the transform
- sets the JVM arguments the agent needs, and the `Assets.zip` path
- runs the server outside the project tree, because a universe under an IDE-watched directory hits
  transient Windows file locks during periodic saves
- forces a single fork, since the server is one per JVM
- makes `check` depend on the task, so `build` runs it

## Applying it

```groovy
plugins {
    id 'hytale-mod' version '0.8.1'
    id 'net.haro0.hyunit' version '0.1.0'
}

dependencies {
    hyunitTestImplementation 'net.haro0.hytale:hyunit-testkit-junit5:0.1.0'
    hyunitTestImplementation 'org.junit.jupiter:junit-jupiter:5.11.3'
}
```

That is the whole setup — there is no `test { }` block to copy.

Server-booting tests live outside the standard `test` source set on purpose: booting takes seconds,
cannot run in parallel, and needs JVM arguments ordinary unit tests should not carry.

`HyUnitPluginTest` uses Gradle TestKit. Note that `JavaForkOptions` hoists `-Dkey=value` out of
`jvmArgs` into `systemProperties`, so assertions check property keys rather than raw arguments.
