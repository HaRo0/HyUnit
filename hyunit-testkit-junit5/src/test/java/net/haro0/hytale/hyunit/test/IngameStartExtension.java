package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.calibration.IngameStart;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.time.Duration;

/**
 * Holds each test after its setup until a player runs {@code /hyunit start}.
 *
 * <p>{@code BeforeTestExecutionCallback} rather than {@code BeforeEachCallback} on purpose: it runs
 * after every {@code @BeforeEach}, so the world is already arranged when the gate is reached and
 * what the player watches is the test body itself.
 *
 * <p>Auto-registered for every test, and a no-op unless {@code hyunit.awaitIngameStart} is set, so
 * an ordinary run neither waits nor needs to know this exists. How long it waits comes from
 * {@code hyunit.ingameStartTimeoutSeconds}, default 600 — long enough to launch a client and join.
 */
public final class IngameStartExtension implements BeforeTestExecutionCallback {

    @Override
    public void beforeTestExecution(ExtensionContext context) {
        IngameStart.awaitIfRequested(
            Duration.ofSeconds(Integer.getInteger("hyunit.ingameStartTimeoutSeconds", 600)));
    }
}
