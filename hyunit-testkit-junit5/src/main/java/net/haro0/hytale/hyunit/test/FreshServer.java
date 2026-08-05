package net.haro0.hytale.hyunit.test;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a test as needing a server of its own rather than the one every other test shares.
 *
 * <p>HyUnit boots <strong>one server per JVM</strong> and hands it to every test, which is what
 * makes a suite of them take seconds rather than minutes. A test that dirties the server in a way
 * later tests would notice — opping a player, changing the world's time, filling a world with
 * entities — has nowhere to put that mess. This is that place.
 *
 * <pre>{@code
 * @FreshServer
 * class SpawnFloodTest extends HytaleServerTest {
 *     @Test
 *     void tenThousandEntitiesDoNotBreakTheTicker(TestWorld world) { ... }
 * }
 * }</pre>
 *
 * <h2>What "fresh" means, exactly</h2>
 *
 * <p>A fresh <strong>process</strong>: an annotated class runs in a JVM of its own, so it gets a
 * freshly booted server with its own {@code Universe}, its own entity stores and none of another
 * test's static state. That is the guarantee, and it is the only one available — the engine holds
 * {@code HytaleServer} and {@code Universe} in {@code private static} fields and stopping a server
 * terminates the JVM, so a second server cannot be raised beside the first or after it.
 *
 * <p><strong>Not a fresh world directory.</strong> The server writes its universe relative to the
 * working directory, which the build sets once per task rather than once per JVM, so saved chunks
 * do survive from one annotated class to the next within a run. A test that needs untouched terrain
 * should generate its own chunks rather than assume it has them.
 *
 * <p><strong>Not free.</strong> Every annotated class pays a full server boot, which is most of the
 * cost of HyUnit's own suite. Reach for this when a test genuinely cannot share, not to isolate a
 * test that merely looks risky.
 *
 * <h2>How it runs</h2>
 *
 * <p>The annotation is a JUnit tag, because that is the one thing a build can filter on: Gradle
 * selects tests by name or tag and cannot see an annotation. HyUnit's own build runs the tagged
 * tests in {@code freshServerTests}, one JVM per class, and excludes them from {@code test} so the
 * shared-server run stays fast. Consumers of the Gradle plugin get {@code hyunitFreshServerTest}
 * for the same purpose. Running {@code test} triggers the fresh-server task afterwards, so a tagged
 * test cannot be silently skipped by the command everyone actually types.
 *
 * <p>These tests run one at a time, never concurrently: a fresh JVM per class is not a second
 * server running beside the first, it is the same single server booted again. The annotation
 * carries {@link Execution} and {@link ResourceLock} so that stays true if JUnit's parallel
 * execution is ever turned on — two servers cannot share a JVM, and two JVMs would fight over the
 * port.
 *
 * <p><strong>Classes only.</strong> A JVM is forked per class, so a method-level mark would have
 * quietly pulled its siblings into the fresh-server run with it — a whole class isolated because one
 * method asked. Isolation is a property of the class here, and the annotation says so rather than
 * documenting a caveat.
 */
@Documented
@Inherited
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Tag(FreshServer.TAG)
@Execution(ExecutionMode.SAME_THREAD)
@ResourceLock(FreshServer.TAG)
public @interface FreshServer {

    /** The JUnit tag this annotation applies, and what the build filters on. */
    String TAG = "fresh-server";
}
