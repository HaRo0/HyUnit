package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;
import org.junit.jupiter.api.extension.ExtensionContext.Store;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;

/**
 * Boots the in-process Hytale server once per JVM and injects {@link TestServer} and
 * {@link TestWorld} into test methods and constructors.
 *
 * <p>Players are created explicitly with {@link TestServer#join(String)} rather than injected,
 * because a simulated player needs a username the framework cannot infer.
 */
public final class HytaleServerExtension implements BeforeAllCallback, ParameterResolver {

    private static final Namespace NAMESPACE = Namespace.create(HytaleServerExtension.class);

    @Override
    public void beforeAll(ExtensionContext context) {
        Store store = context.getRoot().getStore(NAMESPACE);
        store.getOrComputeIfAbsent("server", key -> {
            TestServer.boot();
            return (Store.CloseableResource) TestServer::shutdown;
        });
    }

    @Override
    public boolean supportsParameter(ParameterContext parameter, ExtensionContext context) {
        Class<?> type = parameter.getParameter().getType();
        return type == TestServer.class || type == TestWorld.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameter, ExtensionContext context) {
        TestServer server = TestServer.boot();
        return parameter.getParameter().getType() == TestServer.class ? server : server.world();
    }
}
