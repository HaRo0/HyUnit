# example

A minimal mod that consumes HyUnit exactly as a modder would. **Not published**, and not a sample
to copy so much as a test: it is the only thing that exercises the *documented consumer setup*.

It applies `net.haro0.hyunit` from the included build, depends on `hyunit-testkit-junit5` as a real
dependency, and puts its tests in `src/hyunitTest/java`. If the Gradle plugin breaks, or the README
instructions stop working, this module fails — nothing else would notice, because every other
module wires itself up internally.

```
./gradlew :example:hyunitTest
```

It also applies `hytale-mod`, because its `main` sources are a real Hytale plugin and need the
engine types — the same as any mod using HyUnit.
