package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.world.WorldTickers;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import java.util.List;

import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;
import org.junit.jupiter.api.extension.ExtensionContext.Store;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;

/**
 * Boots the in-process Hytale server once per JVM, injects {@link TestServer} and
 * {@link TestWorld} into test methods and constructors, and unfreezes the world after each test.
 *
 * <p>Players are created explicitly with {@link TestServer#join(String)} rather than injected,
 * because a simulated player needs a username the framework cannot infer.
 *
 * <p>The server is shared by every test in the JVM, so a freeze is shared too. Without the reset a
 * test that froze the world and then failed — or simply forgot to resume — left every later test
 * running against a world nothing advances, and those tests fail for a reason that has nothing to
 * do with what they assert. Resuming <em>after</em> a test cannot take a freeze away from a test
 * that wanted one, because by then it has finished with it.
 */
public final class HytaleServerExtension
    implements BeforeAllCallback, AfterEachCallback, ParameterResolver {

    private static final Namespace NAMESPACE = Namespace.create(HytaleServerExtension.class);

    @Override
    public void beforeAll(ExtensionContext context) {
        Store store = context.getRoot().getStore(NAMESPACE);
        store.getOrComputeIfAbsent("server", key -> {
            TestServer.boot();
            return (Store.CloseableResource) TestServer::shutdown;
        });
    }

    /**
     * Returns the shared world to normal ticking, so a freeze cannot outlive the test that took it.
     *
     * <p>Deliberately unconditional rather than guarded by {@link TestWorld#isFrozen()}: a world
     * left mid-step is manual without being frozen, and that leaks just as badly.
     */
    @Override
    public void afterEach(ExtensionContext context) {
        TestServer server = TestServer.get();
        server.world().resume();
        removeScratchWorlds(server);
    }

    /**
     * Removes the worlds a test created, so the next test does not inherit them.
     *
     * <p><strong>Resume before removing, always.</strong> {@code Universe.removeWorld} drains the
     * world's players through a task posted to that world's own executor and then blocks on it with
     * no timeout, and that queue is only drained inside {@code World.tick} — which a frozen world
     * never reaches. Removing a frozen world is therefore not a slow teardown but a permanent wedge,
     * and demonstrating two worlds ticking independently requires freezing one, so the dangerous
     * case is the ordinary one.
     *
     * <p>The removal's own answer is checked: it returns false when a listener vetoes, and ignoring
     * that would leave the world alive while the ledger believed otherwise.
     */
    private static void removeScratchWorlds(TestServer server) {
        if (server.scratchWorlds().isEmpty()) {
            return;
        }
        Universe universe = TestServer.get().universe();
        for (String name : List.copyOf(server.scratchWorlds())) {
            World world = universe.getWorld(name);
            if (world != null) {
                WorldTickers.of(world).resumeBaseTicks();
            }
            if (!universe.removeWorld(name)) {
                throw new IllegalStateException("Removing the scratch world '" + name + "' was"
                    + " refused, so it is still live and every later test in this JVM inherits it.");
            }
            server.scratchWorlds().remove(name);
        }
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
