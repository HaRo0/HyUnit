package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestServer;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Proves {@link FreshServer} actually forks, rather than merely being a tag nobody acts on.
 *
 * <p>Half of the evidence is here and half is in {@link FreshServerIsolationSecondTest}: both
 * increment the same static counter and both assert they saw it at zero. Two classes sharing a JVM
 * would share the counter, so the second to run would see one and fail. Dropping {@code forkEvery}
 * from the task is enough to make that happen, which is what makes this a check on the build rather
 * than on the annotation's spelling.
 *
 * <p>Neither class can run under {@code test}, which excludes the tag — so a failure here also
 * means the two tasks disagree about who owns these tests.
 */
@FreshServer
class FreshServerIsolationTest extends HytaleServerTest {

    /**
     * Static, and deliberately not reset. Its whole job is to remember whether this JVM has already
     * run one of these classes.
     */
    static final AtomicInteger CLASSES_IN_THIS_JVM = new AtomicInteger();

    @Test
    void thisClassHasAJvmToItself(TestServer server) {
        assertEquals(0, CLASSES_IN_THIS_JVM.getAndIncrement(),
            "Another @FreshServer class already ran in this JVM, so the fork-per-class the"
                + " annotation promises is not happening and its server is not fresh.");
        assertNotNull(server, "A fresh JVM still has to produce a booted server.");
    }
}
