package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestServer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The other half of {@link FreshServerIsolationTest}. One class alone could not tell a fork from a
 * shared JVM; two asserting the same thing about the same static counter can.
 */
@FreshServer
class FreshServerIsolationSecondTest extends HytaleServerTest {

    @Test
    void thisClassAlsoHasAJvmToItself(TestServer server) {
        assertEquals(0, FreshServerIsolationTest.CLASSES_IN_THIS_JVM.getAndIncrement(),
            "This class shares a JVM with the other @FreshServer class, so neither is getting the"
                + " untouched server the annotation exists to provide.");
        assertNotNull(server, "A fresh JVM still has to produce a booted server.");
    }
}
