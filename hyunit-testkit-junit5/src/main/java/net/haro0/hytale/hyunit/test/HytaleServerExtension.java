package net.haro0.hytale.hyunit.test;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;
import org.junit.jupiter.api.extension.ExtensionContext.Store;

/**
 * JUnit 5 extension that boots the in-process Hytale server once per JVM and shuts
 * it down at the end of the test session.
 *
 * <p>The boot result is stored as a {@link Store.CloseableResource} on the root
 * context, so {@link HytaleServerHarness#shutdown()} runs after all tests complete.
 */
public final class HytaleServerExtension implements BeforeAllCallback {

    private static final Namespace NAMESPACE = Namespace.create(HytaleServerExtension.class);

    @Override
    public void beforeAll(ExtensionContext context) {
        Store store = context.getRoot().getStore(NAMESPACE);
        store.getOrComputeIfAbsent("server", key -> {
            HytaleServerHarness.boot();
            return (Store.CloseableResource) HytaleServerHarness::shutdown;
        });
    }
}
