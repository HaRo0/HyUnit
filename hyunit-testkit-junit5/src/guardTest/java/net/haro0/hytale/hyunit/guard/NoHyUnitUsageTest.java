package net.haro0.hytale.hyunit.guard;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stands in for a consumer who has the testkit on their test classpath but does not use HyUnit.
 *
 * <p>The value is in the JVM this runs in, not the assertion. The task that runs it withholds
 * {@code hyunit.autoInstallAgent} and disables dynamic agent loading, so if
 * {@code HytaleBootSessionListener} ever stops honouring its opt-in guard the agent install will
 * fail at launcher-session open and take this build with it.
 */
class NoHyUnitUsageTest {

    @Test
    void anOrdinaryTestRunsWithoutInstallingAnAgent() {
        assertTrue(true);
    }
}
