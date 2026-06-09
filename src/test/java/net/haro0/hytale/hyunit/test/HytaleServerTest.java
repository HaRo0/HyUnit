package net.haro0.hytale.hyunit.test;

import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Base class for tests that need a running, transformed Hytale server.
 * Extend this and the server is booted once before any test runs.
 */
@ExtendWith(HytaleServerExtension.class)
public abstract class HytaleServerTest {
}
